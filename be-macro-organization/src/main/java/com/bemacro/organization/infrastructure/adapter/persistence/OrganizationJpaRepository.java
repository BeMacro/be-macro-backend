package com.bemacro.organization.infrastructure.adapter.persistence;

import com.bemacro.organization.domain.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrganizationJpaRepository extends JpaRepository<Organization, UUID> {
}
