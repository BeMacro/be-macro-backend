package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.OrganizationMembership;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrganizationMembershipRepository {

    OrganizationMembership save(OrganizationMembership membership);

    Optional<OrganizationMembership> findById(UUID id);

    List<OrganizationMembership> findByOrganizationId(UUID organizationId);

    List<OrganizationMembership> findByUserId(UUID userId);

    Optional<OrganizationMembership> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);

    void deleteById(UUID id);
}
