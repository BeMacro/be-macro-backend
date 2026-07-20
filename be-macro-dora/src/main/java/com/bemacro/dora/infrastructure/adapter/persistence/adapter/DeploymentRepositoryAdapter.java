package com.bemacro.dora.infrastructure.adapter.persistence.adapter;

import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.mapper.DeploymentDataAccessMapper;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DeploymentJpaRepository;
import com.bemacro.dora.model.enums.DeploymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DeploymentRepositoryAdapter implements DeploymentRepository {

    private final DeploymentJpaRepository jpaRepository;
    private final DeploymentDataAccessMapper mapper;

    @Override
    public Deployment save(Deployment deployment) {
        var jpa = mapper.toJpaEntity(deployment);
        var saved = jpaRepository.save(jpa);
        return mapper.toDomain(saved);
    }

    @Override
    public List<Deployment> saveAll(List<Deployment> deployments) {
        var jpaEntities = deployments.stream().map(mapper::toJpaEntity).toList();
        var saved = jpaRepository.saveAll(jpaEntities);
        return mapper.toDomainList(saved);
    }

    @Override
    public Optional<Deployment> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Deployment> findByAnalysisIdAndExternalId(UUID analysisId, String externalId) {
        return jpaRepository.findByDoraAnalysisIdAndExternalId(analysisId, externalId).map(mapper::toDomain);
    }

    @Override
    public List<Deployment> findByAnalysisIdAndExternalIdIn(UUID analysisId, java.util.Collection<String> externalIds) {
        if (externalIds == null || externalIds.isEmpty()) {
            return List.of();
        }
        return mapper.toDomainList(jpaRepository.findByDoraAnalysisIdAndExternalIdIn(analysisId, externalIds));
    }

    @Override
    public List<Deployment> findByAnalysisId(UUID analysisId) {
        return mapper.toDomainList(jpaRepository.findByDoraAnalysisId(analysisId));
    }

    @Override
    public List<Deployment> findByAnalysisIdAndEnvironmentIn(UUID analysisId, List<String> environments) {
        return mapper.toDomainList(jpaRepository.findByDoraAnalysisIdAndEnvironmentIn(analysisId, environments));
    }

    @Override
    public List<Deployment> findByAnalysisIdAndCompletedAtBetween(UUID analysisId, Instant start, Instant end) {
        return mapper.toDomainList(jpaRepository.findByDoraAnalysisIdAndCompletedAtBetween(analysisId, start, end));
    }

    @Override
    public List<Deployment> findByAnalysisIdAndEnvironmentInAndCompletedAtBetween(
            UUID analysisId, List<String> environments, Instant start, Instant end) {
        return mapper.toDomainList(
                jpaRepository.findByDoraAnalysisIdAndEnvironmentInAndCompletedAtBetween(analysisId, environments, start, end));
    }

    @Override
    public List<Deployment> findByAnalysisIdAndStatus(UUID analysisId, DeploymentStatus status) {
        return mapper.toDomainList(jpaRepository.findByDoraAnalysisIdAndStatus(analysisId, status));
    }

    @Override
    public long countByAnalysisId(UUID analysisId) {
        return jpaRepository.countByDoraAnalysisId(analysisId);
    }

    @Override
    public Optional<Deployment> findNextSuccessfulDeployment(UUID analysisId, String environment, Instant after) {
        return jpaRepository.findFirstByDoraAnalysisIdAndEnvironmentAndStatusAndCompletedAtAfterOrderByCompletedAtAsc(
                analysisId, environment, DeploymentStatus.SUCCESS, after).map(mapper::toDomain);
    }

    @Override
    public void deleteByDoraAnalysisId(UUID doraAnalysisId) {
        jpaRepository.deleteByDoraAnalysisId(doraAnalysisId);
    }
}
