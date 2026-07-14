package com.bemacro.organization.infrastructure.adapter.persistence.repository;

import com.bemacro.organization.domain.enums.AnalysisType;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMetricSourceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamMetricSourceJpaRepository extends JpaRepository<TeamMetricSourceJpaEntity, UUID> {

    List<TeamMetricSourceJpaEntity> findByProviderId(UUID providerId);

    Optional<TeamMetricSourceJpaEntity> findByProviderIdAndAnalysisId(UUID providerId, UUID analysisId);

    void deleteByProviderIdAndId(UUID providerId, UUID id);

    boolean existsByProviderIdAndAnalysisId(UUID providerId, UUID analysisId);

    List<TeamMetricSourceJpaEntity> findByProviderIdAndEnabledTrue(UUID providerId);

    List<TeamMetricSourceJpaEntity> findByAnalysisIdAndAnalysisType(UUID analysisId, AnalysisType analysisType);
}
