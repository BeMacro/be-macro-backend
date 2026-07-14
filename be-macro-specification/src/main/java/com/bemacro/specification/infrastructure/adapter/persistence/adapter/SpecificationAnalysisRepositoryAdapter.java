package com.bemacro.specification.infrastructure.adapter.persistence.adapter;

import com.bemacro.specification.application.port.output.SpecificationAnalysisRepository;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.infrastructure.adapter.persistence.mapper.SpecificationDataAccessMapper;
import com.bemacro.specification.infrastructure.adapter.persistence.repository.SpecificationAnalysisJpaRepository;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SpecificationAnalysisRepositoryAdapter implements SpecificationAnalysisRepository {

    private final SpecificationAnalysisJpaRepository jpaRepository;
    private final SpecificationDataAccessMapper mapper;

    @Override
    public SpecificationAnalysis save(SpecificationAnalysis analysis) {
        var jpaEntity = mapper.toJpaEntity(analysis);
        var saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<SpecificationAnalysis> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<SpecificationAnalysis> findAll() {
        return jpaRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<SpecificationAnalysis> findByDatasourceId(UUID datasourceId) {
        return jpaRepository.findByDatasourceId(datasourceId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<SpecificationAnalysis> findByStatus(AnalysisStatus status) {
        return jpaRepository.findByStatus(status).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<SpecificationAnalysis> findByPlatform(AnalysisPlatform platform) {
        return jpaRepository.findByPlatform(platform).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<SpecificationAnalysis> findByDatasourceIdAndStatus(UUID datasourceId, AnalysisStatus status) {
        return jpaRepository.findByDatasourceIdAndStatus(datasourceId, status).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<SpecificationAnalysis> findAnalysesDueForSync(Instant now) {
        return jpaRepository.findAnalysesDueForSync(now).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<SpecificationAnalysis> findAnalysesDueForReanalysis(Instant threshold) {
        return jpaRepository.findAnalysesDueForReanalysis(threshold).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public long countByStatus(AnalysisStatus status) {
        return jpaRepository.countByStatus(status);
    }

    @Override
    public boolean existsByDatasourceIdAndProjectKey(UUID datasourceId, String projectKey) {
        return jpaRepository.existsByDatasourceIdAndProjectKey(datasourceId, projectKey);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
