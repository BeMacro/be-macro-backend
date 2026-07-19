package com.bemacro.access.infrastructure.adapter.persistence.adapter;

import com.bemacro.access.application.port.output.AccessRuleRepository;
import com.bemacro.access.domain.entity.AuthorizationRule;
import com.bemacro.access.infrastructure.adapter.persistence.mapper.AccessDataAccessMapper;
import com.bemacro.access.infrastructure.adapter.persistence.repository.AuthorizationRuleJpaRepository;
import com.bemacro.common.enums.EntityStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RulePersistenceAdapter implements AccessRuleRepository {

    private final AuthorizationRuleJpaRepository jpaRepository;
    private final AccessDataAccessMapper mapper;

    @Override
    public AuthorizationRule save(AuthorizationRule rule) {
        return mapper.toDomain(jpaRepository.save(mapper.toJpaEntity(rule)));
    }

    @Override
    public Optional<AuthorizationRule> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<AuthorizationRule> findByPolicySetId(UUID policySetId) {
        return jpaRepository.findByPolicySetId(policySetId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<AuthorizationRule> findActiveByPolicySetId(UUID policySetId) {
        return jpaRepository.findByPolicySetIdAndStatus(policySetId, EntityStatus.ACTIVE).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
