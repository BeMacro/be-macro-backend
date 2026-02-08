package com.bemacro.bottleneck.infrastructure.adapter.persistence.adapter;

import com.bemacro.bottleneck.application.port.output.RuleSelectionRepository;
import com.bemacro.bottleneck.domain.entity.RuleSelection;
import com.bemacro.bottleneck.domain.valueobject.RuleType;
import com.bemacro.bottleneck.infrastructure.adapter.persistence.repository.RuleSelectionJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RuleSelectionRepositoryAdapter implements RuleSelectionRepository {

    private final RuleSelectionJpaRepository jpaRepository;

    @Override
    public RuleSelection save(RuleSelection selection) {
        return jpaRepository.save(selection);
    }

    @Override
    public List<RuleSelection> saveAll(List<RuleSelection> selections) {
        return jpaRepository.saveAll(selections);
    }

    @Override
    public Optional<RuleSelection> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<RuleSelection> findByScope(String scopeType, UUID scopeId) {
        return jpaRepository.findByScopeTypeAndScopeId(scopeType, scopeId);
    }

    @Override
    public List<RuleSelection> findByScopeAndEnabled(String scopeType, UUID scopeId, boolean enabled) {
        return jpaRepository.findByScopeTypeAndScopeIdAndEnabled(scopeType, scopeId, enabled);
    }

    @Override
    public Optional<RuleSelection> findByScopeAndRule(String scopeType, UUID scopeId, UUID ruleId, RuleType ruleType) {
        return jpaRepository.findByScopeTypeAndScopeIdAndRuleIdAndRuleType(scopeType, scopeId, ruleId, ruleType);
    }

    @Override
    public void deleteByScope(String scopeType, UUID scopeId) {
        jpaRepository.deleteByScopeTypeAndScopeId(scopeType, scopeId);
    }
}
