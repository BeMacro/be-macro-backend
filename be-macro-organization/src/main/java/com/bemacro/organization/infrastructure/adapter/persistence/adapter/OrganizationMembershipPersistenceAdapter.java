package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.organization.application.port.output.OrganizationMembershipRepository;
import com.bemacro.organization.domain.entity.OrganizationMembership;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.OrganizationMembershipJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.mapper.OrganizationDataAccessMapper;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.OrganizationMembershipJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OrganizationMembershipPersistenceAdapter implements OrganizationMembershipRepository {

    private final OrganizationMembershipJpaRepository jpaRepository;
    private final OrganizationDataAccessMapper mapper;

    @Override
    public OrganizationMembership save(OrganizationMembership membership) {
        return mapper.toDomain(jpaRepository.save(mapper.toJpaEntity(membership)));
    }

    @Override
    public Optional<OrganizationMembership> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<OrganizationMembership> findByOrganizationId(UUID organizationId) {
        return jpaRepository.findByOrganizationId(organizationId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<OrganizationMembership> findByUserId(UUID userId) {
        return jpaRepository.findByUserId(userId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<OrganizationMembership> findByOrganizationIdAndUserId(UUID organizationId, UUID userId) {
        return jpaRepository.findByOrganizationIdAndUserId(organizationId, userId).map(mapper::toDomain);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
