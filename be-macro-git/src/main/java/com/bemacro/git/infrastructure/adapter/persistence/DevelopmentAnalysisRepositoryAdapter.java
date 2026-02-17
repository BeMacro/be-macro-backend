package com.bemacro.git.infrastructure.adapter.persistence;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.infrastructure.adapter.persistence.repository.DevelopmentAnalysisJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter implementation for DevelopmentAnalysisRepository.
 *
 * @author Omer Karabas
 */
@Component
@RequiredArgsConstructor
public class DevelopmentAnalysisRepositoryAdapter implements DevelopmentAnalysisRepository {

    private final DevelopmentAnalysisJpaRepository jpaRepository;

    @Override
    public DevelopmentAnalysis save(DevelopmentAnalysis analysis) {
        return jpaRepository.save(analysis);
    }

    @Override
    public Optional<DevelopmentAnalysis> findById(UUID id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<DevelopmentAnalysis> findByDatasourceId(UUID datasourceId) {
        return jpaRepository.findByDatasourceId(datasourceId);
    }

    @Override
    public List<DevelopmentAnalysis> findByStatus(AnalysisStatus status) {
        return jpaRepository.findByStatus(status);
    }

    @Override
    public List<DevelopmentAnalysis> findAllActive() {
        return jpaRepository.findAllActive();
    }

    @Override
    public List<DevelopmentAnalysis> findReadyForSync(Instant now) {
        return jpaRepository.findReadyForSync(now);
    }

    @Override
    public List<DevelopmentAnalysis> findReadyForReanalysis(Instant now) {
        return jpaRepository.findReadyForReanalysis(now);
    }

    @Override
    public List<DevelopmentAnalysis> findStaleRunning(Instant staleThreshold) {
        return jpaRepository.findStaleRunning(staleThreshold);
    }

    @Override
    public Optional<DevelopmentAnalysis> findByRepositoryFullName(String repositoryFullName) {
        return jpaRepository.findByRepositoryFullName(repositoryFullName);
    }

    @Override
    public Optional<DevelopmentAnalysis> findByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName) {
        return jpaRepository.findByDatasourceIdAndRepositoryFullName(datasourceId, repositoryFullName);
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
    public long countByStatus(AnalysisStatus status) {
        return jpaRepository.countByStatus(status);
    }

    @Override
    public List<DevelopmentAnalysis> findAll() {
        return jpaRepository.findAll();
    }
}
