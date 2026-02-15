package com.bemacro.organization.application.port.output;

import com.bemacro.organization.domain.entity.TeamMetricProvider;
import com.bemacro.organization.domain.entity.TeamMetricSource;
import com.bemacro.organization.domain.enums.AnalysisType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamMetricProviderRepository {
    
    TeamMetricProvider save(TeamMetricProvider provider);
    
    Optional<TeamMetricProvider> findById(UUID id);
    
    List<TeamMetricProvider> findByTeamId(UUID teamId);
    
    List<TeamMetricProvider> findByTeamIdAndEnabledTrue(UUID teamId);
    
    void deleteById(UUID id);
    
    TeamMetricSource saveSource(TeamMetricSource source);
    
    List<TeamMetricSource> findSourcesByProviderId(UUID providerId);
    
    Optional<TeamMetricSource> findSourceById(UUID sourceId);
    
    void deleteSourceById(UUID providerId, UUID sourceId);
    
    boolean existsSource(UUID providerId, UUID analysisId);
}
