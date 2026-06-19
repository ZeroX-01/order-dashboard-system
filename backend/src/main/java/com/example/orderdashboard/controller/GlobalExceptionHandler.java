package com.example.orderdashboard.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleMaxSize() {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("success", false);
        err.put("message", "文件大小超过限制（最大 10MB）");
        return ResponseEntity.badRequest().body(err);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneral(Exception e) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("success", false);
        err.put("message", "服务器内部错误：" + e.getMessage());
        return ResponseEntity.internalServerError().body(err);
    }
}
