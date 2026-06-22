package com.example.orderdashboard.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 异常检测规则实体类
 * 支持配置四种异常类型的检测规则，包含阈值和启停控制
 */
@Entity
@Table(name = "anomaly_rules")
public class AnomalyRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 规则类型：ORDER_COUNT-订单量波动, SALES-销售额波动, CONVERSION_RATE-支付转化率, NEW_CUSTOMER-新增客户下降 */
    @Column(name = "rule_type", nullable = false, unique = true, length = 30)
    private String ruleType;

    /** 规则名称（中文显示名） */
    @Column(name = "rule_name", nullable = false, length = 50)
    private String ruleName;

    /** 阈值：波动类规则表示百分比偏差(如30表示±30%)，转化率规则表示最低百分比(如60表示60%) */
    @Column(name = "threshold_value", nullable = false, precision = 8, scale = 2)
    private java.math.BigDecimal thresholdValue;

    /** 基准天数：用于计算历史基准值的天数，默认7天 */
    @Column(name = "baseline_days", nullable = false)
    private Integer baselineDays = 7;

    /** 是否启用该规则 */
    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    /** 规则描述 */
    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "create_time", nullable = false)
    private LocalDateTime createTime;

    @Column(name = "update_time", nullable = false)
    private LocalDateTime updateTime;

    public AnomalyRule() {}

    public AnomalyRule(String ruleType, String ruleName, java.math.BigDecimal thresholdValue,
                       Integer baselineDays, Boolean enabled, String description) {
        this.ruleType = ruleType;
        this.ruleName = ruleName;
        this.thresholdValue = thresholdValue;
        this.baselineDays = baselineDays;
        this.enabled = enabled;
        this.description = description;
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        this.createTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updateTime = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public java.math.BigDecimal getThresholdValue() { return thresholdValue; }
    public void setThresholdValue(java.math.BigDecimal thresholdValue) { this.thresholdValue = thresholdValue; }

    public Integer getBaselineDays() { return baselineDays; }
    public void setBaselineDays(Integer baselineDays) { this.baselineDays = baselineDays; }

    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }

    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
