package com.bemacro.access.infrastructure.adapter.persistence.adapter;

import com.bemacro.access.application.port.output.AccessPolicySetRepository;
import com.bemacro.access.domain.entity.AuthorizationPolicySet;
import com.bemacro.access.infrastructure.adapter.persistence.mapper.AccessDataAccessMapper;
import com.bemacro.access.infrastructure.adapter.persistence.repository.PolicySetJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PolicySetPersistenceAdapter implements AccessPolicySetRepository {

    private final PolicySetJpaRepository jpaRepository;
    private final AccessDataAccessMapper mapper;

    @Override
    public AuthorizationPolicySet save(AuthorizationPolicySet policySet) {
        return mapper.toDomain(jpaRepository.save(mapper.toJpaEntity(policySet)));
    }

    @Override
    public Optional<AuthorizationPolicySet> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<AuthorizationPolicySet> findByOrganizationId(UUID organizationId) {
        return jpaRepository.findByOrganizationId(organizationId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
