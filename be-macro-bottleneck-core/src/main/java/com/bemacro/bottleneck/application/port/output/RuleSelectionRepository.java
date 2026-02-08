package com.bemacro.bottleneck.application.port.output;

import com.bemacro.bottleneck.domain.entity.RuleSelection;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository port for RuleSelection persistence.
 */
public interface RuleSelectionRepository {

    RuleSelection save(RuleSelection selection);

    List<RuleSelection> saveAll(List<RuleSelection> selections);

    Optional<RuleSelection> findById(UUID id);

    List<RuleSelection> findByScope(String scopeType, UUID scopeId);

    List<RuleSelection> findByScopeAndEnabled(String scopeType, UUID scopeId, boolean enabled);

    Optional<RuleSelection> findByScopeAndRule(String scopeType, UUID scopeId, UUID ruleId, com.bemacro.bottleneck.domain.valueobject.RuleType ruleType);

    void deleteByScope(String scopeType, UUID scopeId);
}
