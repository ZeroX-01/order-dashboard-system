-- =====================================================
-- 订单异常分析中心 数据库表结构
-- 数据库类型: H2 (兼容 MySQL 语法，可作为MySQL迁移参考)
-- 说明: JPA ddl-auto=update 会自动创建表，此脚本仅作文档参考
-- =====================================================

-- 异常检测规则表
CREATE TABLE IF NOT EXISTS anomaly_rules (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '规则ID',
    rule_type       VARCHAR(30)    NOT NULL UNIQUE COMMENT '规则类型: ORDER_COUNT/SALES/CONVERSION_RATE/NEW_CUSTOMER',
    rule_name       VARCHAR(50)    NOT NULL COMMENT '规则中文名称',
    threshold_value DECIMAL(8,2)   NOT NULL COMMENT '阈值（百分比）',
    baseline_days   INT            NOT NULL DEFAULT 7 COMMENT '基准天数（历史对比天数）',
    enabled         BOOLEAN        NOT NULL DEFAULT TRUE COMMENT '是否启用',
    description     VARCHAR(255)   COMMENT '规则描述',
    create_time     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间'
);

-- 异常检测记录表
CREATE TABLE IF NOT EXISTS anomaly_records (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '记录ID',
    anomaly_type      VARCHAR(30)    NOT NULL COMMENT '异常类型',
    anomaly_type_name VARCHAR(50)    NOT NULL COMMENT '异常类型中文名',
    metric_name       VARCHAR(50)    NOT NULL COMMENT '异常指标名称',
    anomaly_value     DECIMAL(14,2)  NOT NULL COMMENT '异常值',
    baseline_value    DECIMAL(14,2)  NOT NULL COMMENT '基准值（历史均值或阈值）',
    deviation_percent DECIMAL(8,2)   COMMENT '偏差百分比',
    description       VARCHAR(500)   COMMENT '异常描述',
    related_date      DATE           NOT NULL COMMENT '异常数据日期',
    detect_time       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '检测时间',
    status            VARCHAR(20)    NOT NULL DEFAULT 'PENDING' COMMENT '处理状态: PENDING/HANDLED/IGNORED',
    handle_time       TIMESTAMP      COMMENT '处理时间',
    handle_note       VARCHAR(500)   COMMENT '处理备注'
);

-- 索引
CREATE INDEX IF NOT EXISTS idx_anomaly_records_status ON anomaly_records(status);
CREATE INDEX IF NOT EXISTS idx_anomaly_records_type ON anomaly_records(anomaly_type);
CREATE INDEX IF NOT EXISTS idx_anomaly_records_date ON anomaly_records(related_date);
CREATE INDEX IF NOT EXISTS idx_anomaly_records_detect_time ON anomaly_records(detect_time);

-- 默认规则数据（系统启动时 AnomalyRuleInitializer 会自动插入，此处仅供参考）
-- INSERT INTO anomaly_rules (rule_type, rule_name, threshold_value, baseline_days, enabled, description) VALUES
-- ('ORDER_COUNT',     '订单量异常波动',  30.00, 7, TRUE, '当日订单量较前7日均值波动超过±30%时触发告警'),
-- ('SALES',           '销售额异常波动',  30.00, 7, TRUE, '当日销售额较前7日均值波动超过±30%时触发告警'),
-- ('CONVERSION_RATE', '支付转化率异常',  60.00, 7, TRUE, '当日支付转化率低于60%时触发告警'),
-- ('NEW_CUSTOMER',    '新增客户异常下降', 40.00, 7, TRUE, '当日新增客户数较前7日均值下降超过40%时触发告警');

-- =====================================================
-- 规则类型说明:
-- ORDER_COUNT    : 订单量异常波动  - 对比前N日均值，超过±阈值触发
-- SALES          : 销售额异常波动  - 对比前N日均值，超过±阈值触发
-- CONVERSION_RATE: 支付转化率异常  - 当日转化率低于阈值触发（已完成/非取消订单）
-- NEW_CUSTOMER   : 新增客户异常下降 - 新增客户数下降超过阈值触发
--
-- 处理状态说明:
-- PENDING  : 未处理
-- HANDLED  : 已处理
-- IGNORED  : 已忽略
-- =====================================================
