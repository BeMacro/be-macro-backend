package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.OrganizationSettings;

import java.util.Optional;
import java.util.UUID;

public interface OrganizationSettingsRepository {

    OrganizationSettings save(OrganizationSettings settings);

    Optional<OrganizationSettings> findByOrganizationId(UUID organizationId);

    Optional<OrganizationSettings> findById(UUID id);

    void deleteByOrganizationId(UUID organizationId);
}