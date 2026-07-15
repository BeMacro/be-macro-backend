package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamGroupJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TeamGroupJpaRepository extends JpaRepository<TeamGroupJpaEntity, UUID> {

    List<TeamGroupJpaEntity> findByOrganizationId(UUID organizationId);
}
