package com.example.orderdashboard.controller;

import com.example.orderdashboard.DataInitializer;
import com.example.orderdashboard.model.Order;
import com.example.orderdashboard.service.OrderService;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final DataInitializer dataInitializer;

    public OrderController(OrderService orderService, DataInitializer dataInitializer) {
        this.orderService = orderService;
        this.dataInitializer = dataInitializer;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getOrders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<Order> orderPage = orderService.getOrders(status, category, startDate, endDate, page, size);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", orderPage.getContent());
        result.put("totalElements", orderPage.getTotalElements());
        result.put("totalPages", orderPage.getTotalPages());
        result.put("currentPage", orderPage.getNumber());
        result.put("pageSize", orderPage.getSize());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/import")
    public ResponseEntity<Map<String, Object>> importOrders(@RequestParam("file") MultipartFile file) {
        Map<String, Object> result = new LinkedHashMap<>();
        try {
            int count = orderService.importCsv(file);
            result.put("success", true);
            result.put("message", "成功导入 " + count + " 条订单数据");
            result.put("count", count);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        } catch (IOException e) {
            result.put("success", false);
            result.put("message", "文件读取失败：" + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
        }
    }

    @PostMapping("/mock")
    public ResponseEntity<Map<String, Object>> generateMockData(
            @RequestParam(defaultValue = "50") int count) {

        if (count <= 0 || count > 1000) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("success", false);
            err.put("message", "生成数量需在 1~1000 之间");
            return ResponseEntity.badRequest().body(err);
        }

        List<Order> orders = dataInitializer.generateMockData(count);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", "成功生成 " + orders.size() + " 条模拟订单数据");
        result.put("count", orders.size());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/stats/summary")
    public ResponseEntity<Map<String, Object>> getSummary() {
        Map<String, Object> summary = orderService.getSummary();
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/stats/category")
    public ResponseEntity<List<Map<String, Object>>> getCategoryStats() {
        return ResponseEntity.ok(orderService.getCategoryStats());
    }

    @GetMapping("/stats/daily")
    public ResponseEntity<List<Map<String, Object>>> getDailyStats() {
        return ResponseEntity.ok(orderService.getDailyStats());
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportOrders() {
        try {
            String csv = orderService.exportCsv();
            byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);

            String filename = "orders_export_" +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".csv";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
            headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());

            return new ResponseEntity<>(bytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
