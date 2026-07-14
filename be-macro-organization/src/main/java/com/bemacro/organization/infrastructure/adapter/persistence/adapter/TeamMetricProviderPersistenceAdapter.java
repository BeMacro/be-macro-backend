package com.bemacro.organization.infrastructure.adapter.persistence.adapter;

import com.bemacro.organization.application.port.output.TeamMetricProviderRepository;
import com.bemacro.organization.domain.entity.TeamMetricProvider;
import com.bemacro.organization.domain.entity.TeamMetricSource;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMetricProviderJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.entity.TeamMetricSourceJpaEntity;
import com.bemacro.organization.infrastructure.adapter.persistence.mapper.OrganizationDataAccessMapper;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.TeamMetricProviderJpaRepository;
import com.bemacro.organization.infrastructure.adapter.persistence.repository.TeamMetricSourceJpaRepository;
import jakarta.persistence.EntityManager;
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
    private final OrganizationDataAccessMapper mapper;
    private final EntityManager entityManager;

    @Override
    public TeamMetricProvider save(TeamMetricProvider provider) {
        TeamMetricProviderJpaEntity jpaEntity = mapper.toJpaEntity(provider);
        if (provider.getTeam() != null) {
            jpaEntity.setTeam(entityManager.getReference(TeamJpaEntity.class, provider.getTeam().getId()));
        }
        if (jpaEntity.getSources() != null) {
            for (TeamMetricSourceJpaEntity source : jpaEntity.getSources()) {
                source.setProvider(jpaEntity);
            }
        }
        TeamMetricProviderJpaEntity saved = providerJpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<TeamMetricProvider> findById(UUID id) {
        return providerJpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<TeamMetricProvider> findByTeamId(UUID teamId) {
        return providerJpaRepository.findByTeamId(teamId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<TeamMetricProvider> findByTeamIdAndEnabledTrue(UUID teamId) {
        return providerJpaRepository.findByTeamIdAndEnabledTrue(teamId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        providerJpaRepository.deleteById(id);
    }

    @Override
    public TeamMetricSource saveSource(TeamMetricSource source) {
        TeamMetricSourceJpaEntity jpaEntity = mapper.toJpaEntity(source);
        if (source.getProvider() != null) {
            jpaEntity.setProvider(
                entityManager.getReference(TeamMetricProviderJpaEntity.class, source.getProvider().getId()));
        }
        TeamMetricSourceJpaEntity saved = sourceJpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public List<TeamMetricSource> findSourcesByProviderId(UUID providerId) {
        return sourceJpaRepository.findByProviderId(providerId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<TeamMetricSource> findSourceById(UUID sourceId) {
        return sourceJpaRepository.findById(sourceId).map(mapper::toDomain);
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
