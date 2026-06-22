package com.example.orderdashboard.repository;

import com.example.orderdashboard.model.AnomalyRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnomalyRuleRepository extends JpaRepository<AnomalyRule, Long> {

    /** 按规则类型查找 */
    Optional<AnomalyRule> findByRuleType(String ruleType);

    /** 查询所有启用的规则 */
    List<AnomalyRule> findByEnabledTrue();

    /** 检查规则类型是否已存在 */
    boolean existsByRuleType(String ruleType);
}
