package com.bemacro.organization.infrastructure.adapter.persistence;

import com.bemacro.organization.domain.entity.TeamMetricSource;
import com.bemacro.organization.domain.enums.AnalysisType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamMetricSourceJpaRepository extends JpaRepository<TeamMetricSource, UUID> {
    
    List<TeamMetricSource> findByProviderId(UUID providerId);
    
    Optional<TeamMetricSource> findByProviderIdAndAnalysisId(UUID providerId, UUID analysisId);
    
    void deleteByProviderIdAndId(UUID providerId, UUID id);
    
    boolean existsByProviderIdAndAnalysisId(UUID providerId, UUID analysisId);
    
    List<TeamMetricSource> findByProviderIdAndEnabledTrue(UUID providerId);
    
    List<TeamMetricSource> findByAnalysisIdAndAnalysisType(UUID analysisId, AnalysisType analysisType);
}
