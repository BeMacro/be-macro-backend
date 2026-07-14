package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMetricProviderJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TeamMetricProviderJpaRepository extends JpaRepository<TeamMetricProviderJpaEntity, UUID> {

    List<TeamMetricProviderJpaEntity> findByTeamId(UUID teamId);

    List<TeamMetricProviderJpaEntity> findByTeamIdAndEnabledTrue(UUID teamId);
}
