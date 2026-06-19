package com.example.orderdashboard.service;

import com.example.orderdashboard.model.Order;
import com.example.orderdashboard.repository.OrderRepository;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public Page<Order> getOrders(String status, String category, String startDate, String endDate,
                                  int page, int size) {
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (category != null && !category.isEmpty()) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (startDate != null && !startDate.isEmpty()) {
                try {
                    LocalDateTime start = LocalDate.parse(startDate).atStartOfDay();
                    predicates.add(cb.greaterThanOrEqualTo(root.get("orderTime"), start));
                } catch (DateTimeParseException ignored) {}
            }
            if (endDate != null && !endDate.isEmpty()) {
                try {
                    LocalDateTime end = LocalDate.parse(endDate).atTime(23, 59, 59);
                    predicates.add(cb.lessThanOrEqualTo(root.get("orderTime"), end));
                } catch (DateTimeParseException ignored) {}
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "orderTime"));
        return orderRepository.findAll(spec, pageable);
    }

    public int importCsv(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("文件为空");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".csv")) {
            throw new IllegalArgumentException("仅支持 CSV 格式文件");
        }

        List<Order> orders = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream()))) {
            String[] header = reader.readNext();
            if (header == null) {
                throw new IllegalArgumentException("CSV 文件格式错误：缺少表头");
            }

            String[] line;
            int lineNum = 1;
            while ((line = reader.readNext()) != null) {
                lineNum++;
                if (line.length < 7) {
                    continue;
                }
                try {
                    String orderId = line[0].trim();
                    String userName = line[1].trim();
                    String productName = line[2].trim();
                    String category = line[3].trim();
                    BigDecimal amount = new BigDecimal(line[4].trim());
                    String status = line[5].trim();
                    LocalDateTime orderTime = LocalDateTime.parse(line[6].trim(), formatter);

                    if (orderRepository.existsByOrderId(orderId)) {
                        continue;
                    }

                    Order order = new Order(orderId, userName, productName, category, amount, status, orderTime);
                    orders.add(order);
                } catch (Exception e) {
                    // 跳过格式错误行
                }
            }
        } catch (CsvValidationException e) {
            throw new IllegalArgumentException("CSV 解析失败：" + e.getMessage());
        }

        if (orders.isEmpty()) {
            throw new IllegalArgumentException("未解析到有效数据行，请检查 CSV 格式");
        }

        orderRepository.saveAll(orders);
        return orders.size();
    }

    public long getTotalCount() {
        return orderRepository.count();
    }

    public Map<String, Object> getSummary() {
        Map<String, Object> summary = new LinkedHashMap<>();

        long totalOrders = orderRepository.count();
        summary.put("totalOrders", totalOrders);

        List<Order> allOrders = orderRepository.findAll();
        BigDecimal totalSales = allOrders.stream()
                .map(Order::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        summary.put("totalSales", totalSales.setScale(2, RoundingMode.HALF_UP));

        BigDecimal avgAmount = totalOrders > 0
                ? totalSales.divide(BigDecimal.valueOf(totalOrders), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        summary.put("avgAmount", avgAmount);

        return summary;
    }

    public List<Map<String, Object>> getCategoryStats() {
        List<Order> allOrders = orderRepository.findAll();
        Map<String, BigDecimal> categoryMap = new LinkedHashMap<>();

        for (Order order : allOrders) {
            categoryMap.merge(order.getCategory(), order.getAmount(), BigDecimal::add);
        }

        return categoryMap.entrySet().stream()
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("category", e.getKey());
                    item.put("totalSales", e.getValue().setScale(2, RoundingMode.HALF_UP));
                    return item;
                })
                .collect(Collectors.toList());
    }

    public List<Map<String, Object>> getDailyStats() {
        List<Order> allOrders = orderRepository.findAll();

        Map<LocalDate, BigDecimal> dailyMap = new TreeMap<>();
        for (Order order : allOrders) {
            LocalDate date = order.getOrderTime().toLocalDate();
            dailyMap.merge(date, order.getAmount(), BigDecimal::add);
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        return dailyMap.entrySet().stream()
                .map(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("date", e.getKey().format(fmt));
                    item.put("totalSales", e.getValue().setScale(2, RoundingMode.HALF_UP));
                    item.put("orderCount", allOrders.stream()
                            .filter(o -> o.getOrderTime().toLocalDate().equals(e.getKey()))
                            .count());
                    return item;
                })
                .collect(Collectors.toList());
    }

    public String exportCsv() {
        List<Order> allOrders = orderRepository.findAll(Sort.by(Sort.Direction.DESC, "orderTime"));
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        StringBuilder sb = new StringBuilder();
        sb.append("订单ID,用户名,商品名称,商品分类,订单金额,订单状态,下单时间\n");

        for (Order order : allOrders) {
            sb.append(escapeCsv(order.getOrderId())).append(",");
            sb.append(escapeCsv(order.getUserName())).append(",");
            sb.append(escapeCsv(order.getProductName())).append(",");
            sb.append(escapeCsv(order.getCategory())).append(",");
            sb.append(order.getAmount().toString()).append(",");
            sb.append(escapeCsv(order.getStatus())).append(",");
            sb.append(order.getOrderTime().format(fmt)).append("\n");
        }

        return sb.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
