package com.bemacro.organization.infrastructure.adapter.persistence;

import com.bemacro.organization.domain.entity.TeamMetricProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TeamMetricProviderJpaRepository extends JpaRepository<TeamMetricProvider, UUID> {
    
    List<TeamMetricProvider> findByTeamId(UUID teamId);
    
    List<TeamMetricProvider> findByTeamIdAndEnabledTrue(UUID teamId);
}
