package com.example.orderdashboard.controller;

import com.example.orderdashboard.model.AnomalyRecord;
import com.example.orderdashboard.model.AnomalyRule;
import com.example.orderdashboard.service.AnomalyService;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 异常分析中心 REST API 控制器
 * 提供异常规则配置、异常检测、异常记录查询、统计图表数据接口
 */
@RestController
@RequestMapping("/api/anomaly")
public class AnomalyController {

    private final AnomalyService anomalyService;

    public AnomalyController(AnomalyService anomalyService) {
        this.anomalyService = anomalyService;
    }

    // ==================== 规则管理接口 ====================

    /** 查询所有异常规则 */
    @GetMapping("/rules")
    public ResponseEntity<List<AnomalyRule>> getAllRules() {
        return ResponseEntity.ok(anomalyService.getAllRules());
    }

    /** 查询单个规则 */
    @GetMapping("/rules/{id}")
    public ResponseEntity<?> getRuleById(@PathVariable Long id) {
        return anomalyService.getRuleById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** 新增规则 */
    @PostMapping("/rules")
    public ResponseEntity<Map<String, Object>> createRule(@RequestBody AnomalyRule rule) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            AnomalyRule saved = anomalyService.saveRule(rule);
            result.put("success", true);
            result.put("message", "规则创建成功");
            result.put("data", saved);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /** 更新规则 */
    @PutMapping("/rules/{id}")
    public ResponseEntity<Map<String, Object>> updateRule(@PathVariable Long id,
                                                           @RequestBody AnomalyRule rule) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            AnomalyRule updated = anomalyService.updateRule(id, rule);
            result.put("success", true);
            result.put("message", "规则更新成功");
            result.put("data", updated);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /** 切换规则启停状态 */
    @PutMapping("/rules/{id}/toggle")
    public ResponseEntity<Map<String, Object>> toggleRule(@PathVariable Long id,
                                                           @RequestParam boolean enabled) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            AnomalyRule updated = anomalyService.toggleRule(id, enabled);
            result.put("success", true);
            result.put("message", enabled ? "规则已启用" : "规则已停用");
            result.put("data", updated);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /** 删除规则 */
    @DeleteMapping("/rules/{id}")
    public ResponseEntity<Map<String, Object>> deleteRule(@PathVariable Long id) {
        Map<String, Object> result = new LinkedHashMap<>();
        anomalyService.deleteRule(id);
        result.put("success", true);
        result.put("message", "规则删除成功");
        return ResponseEntity.ok(result);
    }

    // ==================== 异常检测接口 ====================

    /** 手动触发异常检测（指定日期检测单天，或指定days批量检测最近N天，默认检测最近14天） */
    @PostMapping("/detect")
    public ResponseEntity<Map<String, Object>> detectAnomalies(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false, defaultValue = "14") Integer days) {
        Map<String, Object> result = new LinkedHashMap<>();
        int count;
        String dateInfo;
        if (date != null) {
            count = anomalyService.detectAnomalies(date);
            dateInfo = date.toString();
        } else {
            int detectDays = days != null ? days : 14;
            count = anomalyService.detectRecentAnomalies(detectDays);
            dateInfo = "最近" + detectDays + "天";
        }
        result.put("success", true);
        result.put("message", String.format("检测完成（%s），共发现 %d 条异常", dateInfo, count));
        result.put("detectedCount", count);
        return ResponseEntity.ok(result);
    }

    // ==================== 异常记录接口 ====================

    /** 分页查询异常记录 */
    @GetMapping("/records")
    public ResponseEntity<Map<String, Object>> getRecords(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String anomalyType,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<AnomalyRecord> recordPage = anomalyService.getRecords(status, anomalyType, startDate, endDate, page, size);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", recordPage.getContent());
        result.put("totalElements", recordPage.getTotalElements());
        result.put("totalPages", recordPage.getTotalPages());
        result.put("currentPage", recordPage.getNumber());
        result.put("pageSize", recordPage.getSize());
        return ResponseEntity.ok(result);
    }

    /** 查询异常详情 */
    @GetMapping("/records/{id}")
    public ResponseEntity<?> getRecordById(@PathVariable Long id) {
        return anomalyService.getRecordById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** 处理异常（更新状态+备注） */
    @PutMapping("/records/{id}/handle")
    public ResponseEntity<Map<String, Object>> handleRecord(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            String status = body.getOrDefault("status", "HANDLED");
            String note = body.getOrDefault("note", "");
            AnomalyRecord handled = anomalyService.handleRecord(id, status, note);
            result.put("success", true);
            result.put("message", "操作成功");
            result.put("data", handled);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        }
    }

    /** 获取未处理异常数量（红点提醒） */
    @GetMapping("/pending-count")
    public ResponseEntity<Map<String, Object>> getPendingCount() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("count", anomalyService.getPendingCount());
        return ResponseEntity.ok(result);
    }

    // ==================== 统计图表接口 ====================

    /** 异常概览统计 */
    @GetMapping("/stats/summary")
    public ResponseEntity<Map<String, Object>> getAnomalySummary() {
        return ResponseEntity.ok(anomalyService.getAnomalySummary());
    }

    /** 异常趋势数据（最近N天） */
    @GetMapping("/stats/trend")
    public ResponseEntity<List<Map<String, Object>>> getAnomalyTrend(
            @RequestParam(defaultValue = "30") int days) {
        return ResponseEntity.ok(anomalyService.getAnomalyTrend(days));
    }

    /** 异常类型分布数据（饼图） */
    @GetMapping("/stats/type-distribution")
    public ResponseEntity<List<Map<String, Object>>> getTypeDistribution() {
        return ResponseEntity.ok(anomalyService.getAnomalyTypeDistribution());
    }

    /** 异常处理效率数据 */
    @GetMapping("/stats/efficiency")
    public ResponseEntity<Map<String, Object>> getHandleEfficiency() {
        return ResponseEntity.ok(anomalyService.getHandleEfficiency());
    }
}
