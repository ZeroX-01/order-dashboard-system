package com.example.orderdashboard.service;

import com.example.orderdashboard.model.AnomalyRecord;
import com.example.orderdashboard.model.AnomalyRule;
import com.example.orderdashboard.model.Order;
import com.example.orderdashboard.repository.AnomalyRecordRepository;
import com.example.orderdashboard.repository.AnomalyRuleRepository;
import com.example.orderdashboard.repository.OrderRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 异常检测服务
 * 负责异常规则管理、定时异常检测、异常记录查询与统计
 */
@Service
public class AnomalyService {

    private final AnomalyRuleRepository ruleRepository;
    private final AnomalyRecordRepository recordRepository;
    private final OrderRepository orderRepository;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public AnomalyService(AnomalyRuleRepository ruleRepository,
                          AnomalyRecordRepository recordRepository,
                          OrderRepository orderRepository) {
        this.ruleRepository = ruleRepository;
        this.recordRepository = recordRepository;
        this.orderRepository = orderRepository;
    }

    // ==================== 规则管理 ====================

    /** 查询所有规则 */
    public List<AnomalyRule> getAllRules() {
        return ruleRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    /** 根据ID查询规则 */
    public Optional<AnomalyRule> getRuleById(Long id) {
        return ruleRepository.findById(id);
    }

    /** 新增或更新规则 */
    @Transactional
    public AnomalyRule saveRule(AnomalyRule rule) {
        if (rule.getId() == null) {
            if (ruleRepository.existsByRuleType(rule.getRuleType())) {
                throw new IllegalArgumentException("该规则类型已存在");
            }
        }
        return ruleRepository.save(rule);
    }

    /** 更新规则 */
    @Transactional
    public AnomalyRule updateRule(Long id, AnomalyRule ruleData) {
        AnomalyRule existing = ruleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("规则不存在"));
        existing.setRuleName(ruleData.getRuleName());
        existing.setThresholdValue(ruleData.getThresholdValue());
        existing.setBaselineDays(ruleData.getBaselineDays() != null ? ruleData.getBaselineDays() : 7);
        existing.setEnabled(ruleData.getEnabled() != null ? ruleData.getEnabled() : true);
        existing.setDescription(ruleData.getDescription());
        return ruleRepository.save(existing);
    }

    /** 切换规则启停状态 */
    @Transactional
    public AnomalyRule toggleRule(Long id, boolean enabled) {
        AnomalyRule rule = ruleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("规则不存在"));
        rule.setEnabled(enabled);
        return ruleRepository.save(rule);
    }

    /** 删除规则 */
    @Transactional
    public void deleteRule(Long id) {
        ruleRepository.deleteById(id);
    }

    // ==================== 异常检测（定时任务） ====================

    /**
     * 每天凌晨2点自动执行异常检测
     * 检测昨天的数据（保证数据完整性）
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void scheduledDetect() {
        detectAnomalies(LocalDate.now().minusDays(1));
    }

    /**
     * 批量检测最近N天的异常（用于初始化时补检）
     */
    @Transactional
    public int detectRecentAnomalies(int days) {
        int total = 0;
        LocalDate today = LocalDate.now();
        // 从最早的日期开始检测，确保基准数据可用
        for (int i = days - 1; i >= 1; i--) {
            total += detectAnomalies(today.minusDays(i));
        }
        return total;
    }

    /**
     * 手动触发检测（检测指定日期数据，用于演示和补检）
     */
    @Transactional
    public int detectAnomalies(LocalDate targetDate) {
        List<AnomalyRule> enabledRules = ruleRepository.findByEnabledTrue();
        if (enabledRules.isEmpty()) {
            return 0;
        }

        // 获取基准期数据（基准天数）和目标日数据
        // 基准期：targetDate 前 baselineDays 天
        int maxBaselineDays = enabledRules.stream()
                .mapToInt(AnomalyRule::getBaselineDays).max().orElse(7);

        LocalDate baselineStart = targetDate.minusDays(maxBaselineDays);
        LocalDate baselineEnd = targetDate.minusDays(1);

        List<Order> baselineOrders = orderRepository.findByOrderTimeBetween(
                baselineStart.atStartOfDay(), baselineEnd.atTime(23, 59, 59));
        List<Order> targetOrders = orderRepository.findByOrderTimeBetween(
                targetDate.atStartOfDay(), targetDate.atTime(23, 59, 59));

        int detectedCount = 0;

        for (AnomalyRule rule : enabledRules) {
            // 如果该日该类型已检测过，跳过
            if (recordRepository.existsByAnomalyTypeAndRelatedDate(rule.getRuleType(), targetDate)) {
                continue;
            }
            AnomalyRecord record = checkRule(rule, targetDate, baselineOrders, targetOrders);
            if (record != null) {
                recordRepository.save(record);
                detectedCount++;
            }
        }
        return detectedCount;
    }

    /**
     * 对单条规则执行检测，若检测到异常返回AnomalyRecord，否则返回null
     */
    private AnomalyRecord checkRule(AnomalyRule rule, LocalDate targetDate,
                                     List<Order> baselineOrders, List<Order> targetOrders) {
        int baselineDays = rule.getBaselineDays() != null ? rule.getBaselineDays() : 7;
        BigDecimal threshold = rule.getThresholdValue();

        // 筛选出实际基准天数内的订单
        LocalDate actualBaselineStart = targetDate.minusDays(baselineDays);
        List<Order> actualBaselineOrders = baselineOrders.stream()
                .filter(o -> !o.getOrderTime().toLocalDate().isBefore(actualBaselineStart))
                .collect(Collectors.toList());

        String type = rule.getRuleType();

        switch (type) {
            case "ORDER_COUNT":
                return checkOrderCount(rule, targetDate, actualBaselineOrders, targetOrders, baselineDays, threshold);
            case "SALES":
                return checkSales(rule, targetDate, actualBaselineOrders, targetOrders, baselineDays, threshold);
            case "CONVERSION_RATE":
                return checkConversionRate(rule, targetDate, targetOrders, threshold);
            case "NEW_CUSTOMER":
                return checkNewCustomer(rule, targetDate, actualBaselineOrders, targetOrders,
                        baselineDays, threshold);
            default:
                return null;
        }
    }

    /** 检测订单量异常波动 */
    private AnomalyRecord checkOrderCount(AnomalyRule rule, LocalDate targetDate,
                                           List<Order> baselineOrders, List<Order> targetOrders,
                                           int baselineDays, BigDecimal threshold) {
        long targetCount = targetOrders.size();
        // 基准期日均订单量
        BigDecimal avgDailyCount = baselineDays > 0
                ? BigDecimal.valueOf(baselineOrders.size()).divide(BigDecimal.valueOf(baselineDays), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        if (avgDailyCount.compareTo(BigDecimal.ZERO) == 0) {
            return null; // 基准期无数据，无法检测
        }

        BigDecimal deviation = calculateDeviation(BigDecimal.valueOf(targetCount), avgDailyCount);
        if (deviation.abs().compareTo(threshold) > 0) {
            String direction = deviation.compareTo(BigDecimal.ZERO) > 0 ? "上升" : "下降";
            String desc = String.format("%s 订单量为%d单，较前%d日均值%.0f单%s%.1f%%，超过阈值±%.0f%%",
                    targetDate.format(DATE_FMT), targetCount, baselineDays, avgDailyCount,
                    direction, deviation.abs(), threshold);
            return new AnomalyRecord("ORDER_COUNT", "订单量异常波动", "订单量",
                    BigDecimal.valueOf(targetCount), avgDailyCount, deviation, desc, targetDate);
        }
        return null;
    }

    /** 检测销售额异常波动 */
    private AnomalyRecord checkSales(AnomalyRule rule, LocalDate targetDate,
                                      List<Order> baselineOrders, List<Order> targetOrders,
                                      int baselineDays, BigDecimal threshold) {
        BigDecimal targetSales = targetOrders.stream()
                .map(Order::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal baselineTotalSales = baselineOrders.stream()
                .map(Order::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avgDailySales = baselineDays > 0
                ? baselineTotalSales.divide(BigDecimal.valueOf(baselineDays), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        if (avgDailySales.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }

        BigDecimal deviation = calculateDeviation(targetSales, avgDailySales);
        if (deviation.abs().compareTo(threshold) > 0) {
            String direction = deviation.compareTo(BigDecimal.ZERO) > 0 ? "上升" : "下降";
            String desc = String.format("%s 销售额为¥%.2f，较前%d日均值¥%.2f%s%.1f%%，超过阈值±%.0f%%",
                    targetDate.format(DATE_FMT), targetSales, baselineDays, avgDailySales,
                    direction, deviation.abs(), threshold);
            return new AnomalyRecord("SALES", "销售额异常波动", "销售额",
                    targetSales.setScale(2, RoundingMode.HALF_UP),
                    avgDailySales.setScale(2, RoundingMode.HALF_UP),
                    deviation.setScale(2, RoundingMode.HALF_UP), desc, targetDate);
        }
        return null;
    }

    /** 检测支付转化率异常 */
    private AnomalyRecord checkConversionRate(AnomalyRule rule, LocalDate targetDate,
                                               List<Order> targetOrders, BigDecimal threshold) {
        if (targetOrders.isEmpty()) {
            return null;
        }
        long completedCount = targetOrders.stream()
                .filter(o -> "已完成".equals(o.getStatus())).count();
        long totalCount = targetOrders.stream()
                .filter(o -> !"已取消".equals(o.getStatus())).count();

        if (totalCount == 0) {
            return null;
        }

        BigDecimal conversionRate = BigDecimal.valueOf(completedCount * 100)
                .divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP);

        if (conversionRate.compareTo(threshold) < 0) {
            String desc = String.format("%s 支付转化率为%.1f%%（%d/%d笔完成），低于阈值%.0f%%",
                    targetDate.format(DATE_FMT), conversionRate, completedCount, totalCount, threshold);
            return new AnomalyRecord("CONVERSION_RATE", "支付转化率异常", "支付转化率",
                    conversionRate, threshold,
                    conversionRate.subtract(threshold).setScale(2, RoundingMode.HALF_UP),
                    desc, targetDate);
        }
        return null;
    }

    /** 检测新增客户异常下降 */
    private AnomalyRecord checkNewCustomer(AnomalyRule rule, LocalDate targetDate,
                                            List<Order> baselineOrders, List<Order> targetOrders,
                                            int baselineDays, BigDecimal threshold) {
        // 查询全部订单以准确判断"首次下单"客户（与OrderService统计方式一致，内存计算）
        List<Order> allOrders = orderRepository.findAll();

        // 找出每个用户的首次下单日期
        Map<String, LocalDate> firstOrderDateMap = new HashMap<>();
        for (Order o : allOrders) {
            String user = o.getUserName();
            LocalDate orderDate = o.getOrderTime().toLocalDate();
            firstOrderDateMap.merge(user, orderDate, (a, b) -> a.isBefore(b) ? a : b);
        }

        // 目标日新增客户数（首次下单日期=目标日）
        long targetNewCustomers = targetOrders.stream()
                .map(Order::getUserName)
                .filter(u -> targetDate.equals(firstOrderDateMap.get(u)))
                .distinct()
                .count();

        // 基准期日均新增客户数
        LocalDate baselineStart = targetDate.minusDays(baselineDays);
        long baselineNewCustomersTotal = 0;
        for (LocalDate d = baselineStart; !d.isAfter(targetDate.minusDays(1)); d = d.plusDays(1)) {
            LocalDate date = d;
            long cnt = allOrders.stream()
                    .filter(o -> o.getOrderTime().toLocalDate().equals(date))
                    .map(Order::getUserName)
                    .filter(u -> date.equals(firstOrderDateMap.get(u)))
                    .distinct()
                    .count();
            baselineNewCustomersTotal += cnt;
        }

        BigDecimal avgDailyNew = baselineDays > 0
                ? BigDecimal.valueOf(baselineNewCustomersTotal)
                        .divide(BigDecimal.valueOf(baselineDays), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        if (avgDailyNew.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }

        // 只有下降超过阈值时才触发
        BigDecimal deviation = calculateDeviation(BigDecimal.valueOf(targetNewCustomers), avgDailyNew);
        if (deviation.compareTo(BigDecimal.ZERO) < 0 && deviation.abs().compareTo(threshold) > 0) {
            String desc = String.format("%s 新增客户数为%d人，较前%d日均值%.0f人下降%.1f%%，超过阈值%.0f%%",
                    targetDate.format(DATE_FMT), targetNewCustomers, baselineDays,
                    avgDailyNew, deviation.abs(), threshold);
            return new AnomalyRecord("NEW_CUSTOMER", "新增客户异常下降", "新增客户数",
                    BigDecimal.valueOf(targetNewCustomers), avgDailyNew,
                    deviation.setScale(2, RoundingMode.HALF_UP), desc, targetDate);
        }
        return null;
    }

    /**
     * 计算偏差百分比：(actual - baseline) / baseline * 100
     */
    private BigDecimal calculateDeviation(BigDecimal actual, BigDecimal baseline) {
        if (baseline.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return actual.subtract(baseline)
                .multiply(BigDecimal.valueOf(100))
                .divide(baseline, 2, RoundingMode.HALF_UP);
    }

    // ==================== 异常记录查询 ====================

    /** 分页查询异常记录（支持筛选） */
    public Page<AnomalyRecord> getRecords(String status, String anomalyType, String startDate,
                                           String endDate, int page, int size) {
        Specification<AnomalyRecord> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (anomalyType != null && !anomalyType.isEmpty()) {
                predicates.add(cb.equal(root.get("anomalyType"), anomalyType));
            }
            if (startDate != null && !startDate.isEmpty()) {
                try {
                    LocalDate start = LocalDate.parse(startDate);
                    predicates.add(cb.greaterThanOrEqualTo(root.get("relatedDate"), start));
                } catch (Exception ignored) {}
            }
            if (endDate != null && !endDate.isEmpty()) {
                try {
                    LocalDate end = LocalDate.parse(endDate);
                    predicates.add(cb.lessThanOrEqualTo(root.get("relatedDate"), end));
                } catch (Exception ignored) {}
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "detectTime"));
        return recordRepository.findAll(spec, pageable);
    }

    /** 根据ID查询异常记录 */
    public Optional<AnomalyRecord> getRecordById(Long id) {
        return recordRepository.findById(id);
    }

    /** 处理异常（更新状态） */
    @Transactional
    public AnomalyRecord handleRecord(Long id, String status, String note) {
        AnomalyRecord record = recordRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("异常记录不存在"));
        record.setStatus(status);
        if ("HANDLED".equals(status) || "IGNORED".equals(status)) {
            record.setHandleTime(LocalDateTime.now());
        }
        record.setHandleNote(note);
        return recordRepository.save(record);
    }

    /** 获取未处理异常数量（红点提醒） */
    public long getPendingCount() {
        return recordRepository.countByStatus("PENDING");
    }

    // ==================== 统计图表数据 ====================

    /** 获取异常概览统计 */
    public Map<String, Object> getAnomalySummary() {
        Map<String, Object> summary = new LinkedHashMap<>();
        long total = recordRepository.count();
        long pending = recordRepository.countByStatus("PENDING");
        long handled = recordRepository.countByStatus("HANDLED");
        long ignored = recordRepository.countByStatus("IGNORED");

        summary.put("totalAnomalies", total);
        summary.put("pendingCount", pending);
        summary.put("handledCount", handled);
        summary.put("ignoredCount", ignored);

        // 平均处理时长（小时）
        List<AnomalyRecord> handledRecords = recordRepository.findAllHandledRecords();
        double avgHours = handledRecords.stream()
                .filter(r -> r.getHandleTime() != null)
                .mapToLong(r -> Duration.between(r.getDetectTime(), r.getHandleTime()).toHours())
                .average()
                .orElse(0.0);
        summary.put("avgHandleHours", Math.round(avgHours * 10.0) / 10.0);

        // 处理率
        double handleRate = total > 0 ? (handled + ignored) * 100.0 / total : 0;
        summary.put("handleRate", Math.round(handleRate * 10.0) / 10.0);

        return summary;
    }

    /** 获取异常趋势数据（最近N天按日统计） */
    public List<Map<String, Object>> getAnomalyTrend(int days) {
        LocalDate startDate = LocalDate.now().minusDays(days - 1);
        List<Object[]> trendData = recordRepository.countByDateTrend(startDate);

        Map<LocalDate, Long> trendMap = new LinkedHashMap<>();
        // 填充所有日期（包括0异常的天）
        for (LocalDate d = startDate; !d.isAfter(LocalDate.now()); d = d.plusDays(1)) {
            trendMap.put(d, 0L);
        }
        for (Object[] row : trendData) {
            LocalDate date = (LocalDate) row[0];
            Long count = ((Number) row[1]).longValue();
            trendMap.put(date, count);
        }
        return trendMap.entrySet().stream()
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("date", e.getKey().format(DATE_FMT));
                    item.put("count", e.getValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    /** 获取异常类型分布数据（饼图） */
    public List<Map<String, Object>> getAnomalyTypeDistribution() {
        List<Object[]> data = recordRepository.countByAnomalyType();
        return data.stream().map(row -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", (String) row[0]);
            item.put("typeName", (String) row[1]);
            item.put("count", ((Number) row[2]).longValue());
            return item;
        }).collect(Collectors.toList());
    }

    /** 获取异常处理效率数据（处理状态分布+平均时长） */
    public Map<String, Object> getHandleEfficiency() {
        Map<String, Object> result = new LinkedHashMap<>();

        // 状态分布
        List<Object[]> statusData = recordRepository.countByStatusGroup();
        Map<String, Long> statusMap = new LinkedHashMap<>();
        statusMap.put("PENDING", 0L);
        statusMap.put("HANDLED", 0L);
        statusMap.put("IGNORED", 0L);
        for (Object[] row : statusData) {
            statusMap.put((String) row[0], ((Number) row[1]).longValue());
        }
        result.put("statusDistribution", statusMap);

        // 近7天每日处理量 vs 新增量
        LocalDate startDate = LocalDate.now().minusDays(6);
        List<AnomalyRecord> recentRecords = recordRepository.findRecentRecords(startDate);

        Map<LocalDate, long[]> dailyMap = new LinkedHashMap<>();
        for (LocalDate d = startDate; !d.isAfter(LocalDate.now()); d = d.plusDays(1)) {
            dailyMap.put(d, new long[]{0, 0}); // [新增, 处理]
        }
        for (AnomalyRecord r : recentRecords) {
            LocalDate detectDate = r.getDetectTime().toLocalDate();
            if (dailyMap.containsKey(detectDate)) {
                dailyMap.get(detectDate)[0]++;
            }
            if (r.getHandleTime() != null && ("HANDLED".equals(r.getStatus()) || "IGNORED".equals(r.getStatus()))) {
                LocalDate handleDate = r.getHandleTime().toLocalDate();
                if (dailyMap.containsKey(handleDate)) {
                    dailyMap.get(handleDate)[1]++;
                }
            }
        }

        List<Map<String, Object>> dailyTrend = dailyMap.entrySet().stream()
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("date", e.getKey().format(DATE_FMT));
                    item.put("newCount", e.getValue()[0]);
                    item.put("handledCount", e.getValue()[1]);
                    return item;
                })
                .collect(Collectors.toList());
        result.put("dailyTrend", dailyTrend);

        return result;
    }
}
