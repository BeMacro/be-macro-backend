package com.bemacro.organization.infrastructure.adapter.persistence;

import com.bemacro.organization.application.port.output.TeamMetricProviderRepository;
import com.bemacro.organization.domain.entity.TeamMetricProvider;
import com.bemacro.organization.domain.entity.TeamMetricSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TeamMetricProviderPersistenceAdapter implements TeamMetricProviderRepository {

    private final TeamMetricProviderJpaRepository providerJpaRepository;
    private final TeamMetricSourceJpaRepository sourceJpaRepository;

    @Override
    public TeamMetricProvider save(TeamMetricProvider provider) {
        return providerJpaRepository.save(provider);
    }

    @Override
    public Optional<TeamMetricProvider> findById(UUID id) {
        return providerJpaRepository.findById(id);
    }

    @Override
    public List<TeamMetricProvider> findByTeamId(UUID teamId) {
        return providerJpaRepository.findByTeamId(teamId);
    }

    @Override
    public List<TeamMetricProvider> findByTeamIdAndEnabledTrue(UUID teamId) {
        return providerJpaRepository.findByTeamIdAndEnabledTrue(teamId);
    }

    @Override
    public void deleteById(UUID id) {
        providerJpaRepository.deleteById(id);
    }

    @Override
    public TeamMetricSource saveSource(TeamMetricSource source) {
        return sourceJpaRepository.save(source);
    }

    @Override
    public List<TeamMetricSource> findSourcesByProviderId(UUID providerId) {
        return sourceJpaRepository.findByProviderId(providerId);
    }

    @Override
    public Optional<TeamMetricSource> findSourceById(UUID sourceId) {
        return sourceJpaRepository.findById(sourceId);
    }

    @Override
    public void deleteSourceById(UUID providerId, UUID sourceId) {
        sourceJpaRepository.deleteByProviderIdAndId(providerId, sourceId);
    }

    @Override
    public boolean existsSource(UUID providerId, UUID analysisId) {
        return sourceJpaRepository.existsByProviderIdAndAnalysisId(providerId, analysisId);
    }
}
