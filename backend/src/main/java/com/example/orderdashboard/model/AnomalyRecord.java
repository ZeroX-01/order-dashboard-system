package com.example.orderdashboard.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 异常检测记录实体类
 * 记录每次检测发现的异常信息，包含异常类型、指标值、处理状态等
 */
@Entity
@Table(name = "anomaly_records")
public class AnomalyRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 异常类型：ORDER_COUNT/SALES/CONVERSION_RATE/NEW_CUSTOMER */
    @Column(name = "anomaly_type", nullable = false, length = 30)
    private String anomalyType;

    /** 异常类型中文名称 */
    @Column(name = "anomaly_type_name", nullable = false, length = 50)
    private String anomalyTypeName;

    /** 异常指标名称（如"订单量"、"销售额"、"支付转化率"、"新增客户数"） */
    @Column(name = "metric_name", nullable = false, length = 50)
    private String metricName;

    /** 实际检测到的异常值 */
    @Column(name = "anomaly_value", nullable = false, precision = 14, scale = 2)
    private BigDecimal anomalyValue;

    /** 基准值（历史均值或阈值） */
    @Column(name = "baseline_value", nullable = false, precision = 14, scale = 2)
    private BigDecimal baselineValue;

    /** 偏差百分比 */
    @Column(name = "deviation_percent", precision = 8, scale = 2)
    private BigDecimal deviationPercent;

    /** 异常描述 */
    @Column(name = "description", length = 500)
    private String description;

    /** 异常相关日期（被检测的数据日期） */
    @Column(name = "related_date", nullable = false)
    private LocalDate relatedDate;

    /** 检测时间 */
    @Column(name = "detect_time", nullable = false)
    private LocalDateTime detectTime;

    /** 处理状态：PENDING-未处理, HANDLED-已处理, IGNORED-已忽略 */
    @Column(name = "status", nullable = false, length = 20)
    private String status = "PENDING";

    /** 处理时间 */
    @Column(name = "handle_time")
    private LocalDateTime handleTime;

    /** 处理备注 */
    @Column(name = "handle_note", length = 500)
    private String handleNote;

    public AnomalyRecord() {}

    public AnomalyRecord(String anomalyType, String anomalyTypeName, String metricName,
                         BigDecimal anomalyValue, BigDecimal baselineValue, BigDecimal deviationPercent,
                         String description, LocalDate relatedDate) {
        this.anomalyType = anomalyType;
        this.anomalyTypeName = anomalyTypeName;
        this.metricName = metricName;
        this.anomalyValue = anomalyValue;
        this.baselineValue = baselineValue;
        this.deviationPercent = deviationPercent;
        this.description = description;
        this.relatedDate = relatedDate;
        this.detectTime = LocalDateTime.now();
        this.status = "PENDING";
    }

    @PrePersist
    protected void onCreate() {
        if (this.detectTime == null) {
            this.detectTime = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = "PENDING";
        }
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getAnomalyType() { return anomalyType; }
    public void setAnomalyType(String anomalyType) { this.anomalyType = anomalyType; }

    public String getAnomalyTypeName() { return anomalyTypeName; }
    public void setAnomalyTypeName(String anomalyTypeName) { this.anomalyTypeName = anomalyTypeName; }

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public BigDecimal getAnomalyValue() { return anomalyValue; }
    public void setAnomalyValue(BigDecimal anomalyValue) { this.anomalyValue = anomalyValue; }

    public BigDecimal getBaselineValue() { return baselineValue; }
    public void setBaselineValue(BigDecimal baselineValue) { this.baselineValue = baselineValue; }

    public BigDecimal getDeviationPercent() { return deviationPercent; }
    public void setDeviationPercent(BigDecimal deviationPercent) { this.deviationPercent = deviationPercent; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getRelatedDate() { return relatedDate; }
    public void setRelatedDate(LocalDate relatedDate) { this.relatedDate = relatedDate; }

    public LocalDateTime getDetectTime() { return detectTime; }
    public void setDetectTime(LocalDateTime detectTime) { this.detectTime = detectTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getHandleTime() { return handleTime; }
    public void setHandleTime(LocalDateTime handleTime) { this.handleTime = handleTime; }

    public String getHandleNote() { return handleNote; }
    public void setHandleNote(String handleNote) { this.handleNote = handleNote; }
}
