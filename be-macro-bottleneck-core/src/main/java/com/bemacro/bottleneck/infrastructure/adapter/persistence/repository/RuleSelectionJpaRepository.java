package com.bemacro.bottleneck.infrastructure.adapter.persistence.repository;

import com.bemacro.bottleneck.domain.entity.RuleSelection;
import com.bemacro.bottleneck.domain.valueobject.RuleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RuleSelectionJpaRepository extends JpaRepository<RuleSelection, UUID> {

    List<RuleSelection> findByScopeTypeAndScopeId(String scopeType, UUID scopeId);

    List<RuleSelection> findByScopeTypeAndScopeIdAndEnabled(String scopeType, UUID scopeId, boolean enabled);

    Optional<RuleSelection> findByScopeTypeAndScopeIdAndRuleIdAndRuleType(
            String scopeType, UUID scopeId, UUID ruleId, RuleType ruleType);

    void deleteByScopeTypeAndScopeId(String scopeType, UUID scopeId);
}
