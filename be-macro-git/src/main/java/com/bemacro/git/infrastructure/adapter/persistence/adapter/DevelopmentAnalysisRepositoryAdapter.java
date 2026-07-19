package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.infrastructure.adapter.persistence.entity.DevelopmentAnalysisJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.DevelopmentAnalysisDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.DevelopmentAnalysisJpaRepository;
import com.bemacro.git.infrastructure.adapter.persistence.repository.DevelopmentAnalysisRuleConfigJpaRepository;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DevelopmentAnalysisRepositoryAdapter implements DevelopmentAnalysisRepository {

    private final DevelopmentAnalysisJpaRepository jpaRepository;
    private final DevelopmentAnalysisRuleConfigJpaRepository ruleConfigJpaRepository;
    private final DevelopmentAnalysisDataAccessMapper mapper;

    @Override
    public DevelopmentAnalysis save(DevelopmentAnalysis analysis) {
        DevelopmentAnalysisJpaEntity jpaEntity = mapper.toJpaEntity(analysis);
        DevelopmentAnalysisJpaEntity saved = jpaRepository.save(jpaEntity);
        
        // Save rule configs if present
        if (CollectionUtils.isNotEmpty(analysis.getRuleConfigs())) {
            for (var config : analysis.getRuleConfigs()) {
                var configJpa = mapper.toJpaEntity(config);
                configJpa.setDevelopmentAnalysis(saved);
                ruleConfigJpaRepository.save(configJpa);
            }
        }
        
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<DevelopmentAnalysis> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<DevelopmentAnalysis> findByDatasourceId(UUID datasourceId) {
        return jpaRepository.findByDatasourceId(datasourceId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<DevelopmentAnalysis> findByStatus(com.bemacro.git.domain.valueobject.constants.AnalysisStatus status) {
        return jpaRepository.findByStatus(status).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<DevelopmentAnalysis> findAllActive() {
        return jpaRepository.findAllActive().stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<DevelopmentAnalysis> findReadyForSync(java.time.Instant now) {
        return jpaRepository.findReadyForSync(now).stream()
                .map(mapper::toDomain)
                .filter(DevelopmentAnalysisRepositoryAdapter::isSchedulerEnabled)
                .toList();
    }

    @Override
    public List<DevelopmentAnalysis> findReadyForReanalysis(java.time.Instant now) {
        return jpaRepository.findReadyForReanalysis(now).stream()
                .map(mapper::toDomain)
                .filter(DevelopmentAnalysisRepositoryAdapter::isSchedulerEnabled)
                .toList();
    }

    private static boolean isSchedulerEnabled(DevelopmentAnalysis analysis) {
        var schedulerConfig = analysis.getSchedulerConfig();
        return Objects.isNull(schedulerConfig) || !Boolean.FALSE.equals(schedulerConfig.getSchedulerEnabled());
    }

    @Override
    public List<DevelopmentAnalysis> findStaleRunning(java.time.Instant staleThreshold) {
        return jpaRepository.findStaleRunning(staleThreshold).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<DevelopmentAnalysis> findByRepositoryFullName(String repositoryFullName) {
        return jpaRepository.findByRepositoryFullName(repositoryFullName)
                .map(mapper::toDomain);
    }

    @Override
    public Optional<DevelopmentAnalysis> findByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName) {
        return jpaRepository.findByDatasourceIdAndRepositoryFullName(datasourceId, repositoryFullName)
                .map(mapper::toDomain);
    }

    @Override
    public boolean existsByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName) {
        return jpaRepository.existsByDatasourceIdAndRepositoryFullName(datasourceId, repositoryFullName);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public long countByStatus(com.bemacro.git.domain.valueobject.constants.AnalysisStatus status) {
        return jpaRepository.countByStatus(status);
    }

    @Override
    public List<DevelopmentAnalysis> findAll() {
        return jpaRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
    }
}