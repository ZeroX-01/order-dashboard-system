package com.example.orderdashboard;

import com.example.orderdashboard.model.AnomalyRule;
import com.example.orderdashboard.repository.AnomalyRuleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 异常规则初始化器
 * 系统启动时自动初始化默认的异常检测规则（若不存在）
 */
@Component
@Order(2)
public class AnomalyRuleInitializer implements CommandLineRunner {

    private final AnomalyRuleRepository ruleRepository;

    public AnomalyRuleInitializer(AnomalyRuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    @Override
    public void run(String... args) {
        initDefaultRule("ORDER_COUNT", "订单量异常波动",
                new BigDecimal("30.00"), 7, true,
                "当日订单量较前7日均值波动超过±30%时触发告警");

        initDefaultRule("SALES", "销售额异常波动",
                new BigDecimal("30.00"), 7, true,
                "当日销售额较前7日均值波动超过±30%时触发告警");

        initDefaultRule("CONVERSION_RATE", "支付转化率异常",
                new BigDecimal("60.00"), 7, true,
                "当日支付转化率低于60%时触发告警（支付转化率=已完成订单/总订单）");

        initDefaultRule("NEW_CUSTOMER", "新增客户异常下降",
                new BigDecimal("40.00"), 7, true,
                "当日新增客户数较前7日均值下降超过40%时触发告警");
    }

    private void initDefaultRule(String ruleType, String ruleName, BigDecimal threshold,
                                  int baselineDays, boolean enabled, String description) {
        if (!ruleRepository.existsByRuleType(ruleType)) {
            AnomalyRule rule = new AnomalyRule(ruleType, ruleName, threshold, baselineDays, enabled, description);
            ruleRepository.save(rule);
        }
    }
}
