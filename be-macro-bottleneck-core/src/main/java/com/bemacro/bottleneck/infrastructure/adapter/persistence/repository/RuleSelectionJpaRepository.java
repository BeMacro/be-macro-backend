package com.bemacro.bottleneck.infrastructure.adapter.persistence.repository;

import com.bemacro.bottleneck.domain.valueobject.RuleType;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.entity.RuleSelectionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RuleSelectionJpaRepository extends JpaRepository<RuleSelectionJpaEntity, UUID> {

    List<RuleSelectionJpaEntity> findByScopeTypeAndScopeId(String scopeType, UUID scopeId);

    List<RuleSelectionJpaEntity> findByScopeTypeAndScopeIdAndEnabled(String scopeType, UUID scopeId, boolean enabled);

    Optional<RuleSelectionJpaEntity> findByScopeTypeAndScopeIdAndRuleIdAndRuleType(
            String scopeType, UUID scopeId, UUID ruleId, RuleType ruleType);

    void deleteByScopeTypeAndScopeId(String scopeType, UUID scopeId);
}
