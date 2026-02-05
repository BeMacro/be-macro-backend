package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.FileChurnMetricsRepository;
import com.bemacro.git.domain.entity.FileChurnMetrics;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.FileChurnMetricsDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.FileChurnMetricsJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Repository adapter for FileChurnMetrics entity.
 * Implements the output port using JPA.
 *
 * @author Ömer Karabaş
 */
@Component
@RequiredArgsConstructor
public class FileChurnMetricsRepositoryAdapter implements FileChurnMetricsRepository {

    private final FileChurnMetricsJpaRepository jpaRepository;
    private final FileChurnMetricsDataAccessMapper mapper;

    @Override
    public FileChurnMetrics save(FileChurnMetrics metrics) {
        var entity = mapper.toEntity(metrics);
        var savedEntity = jpaRepository.save(entity);
        return mapper.toDomain(savedEntity);
    }

    @Override
    public List<FileChurnMetrics> saveAll(List<FileChurnMetrics> metrics) {
        var entities = metrics.stream()
                .map(mapper::toEntity)
                .collect(Collectors.toList());
        var savedEntities = jpaRepository.saveAll(entities);
        return savedEntities.stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<FileChurnMetrics> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    public Optional<FileChurnMetrics> findFirstByAnalysisIdAndFilePathAndPeriodEndAfterOrderByPeriodEndDesc(
            UUID analysisId,
            String filePath,
            Instant cutoff
    ) {
        return jpaRepository
                .findFirstByAnalysisIdAndFilePathAndPeriodEndAfterOrderByPeriodEndDesc(analysisId, filePath, cutoff)
                .map(mapper::toDomain);
    }

    @Override
    public List<FileChurnMetrics> findByAnalysisIdAndPeriodEndBetween(
            UUID analysisId,
            Instant periodStart,
            Instant periodEnd
    ) {
        return jpaRepository.findByAnalysisIdAndPeriodEndBetween(analysisId, periodStart, periodEnd).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<FileChurnMetrics> findByAnalysisIdAndFilePathOrderByPeriodEndDesc(
            UUID analysisId,
            String filePath
    ) {
        return jpaRepository.findByAnalysisIdAndFilePathOrderByPeriodEndDesc(analysisId, filePath).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<FileChurnMetrics> findByAnalysisIdAndChangeCountGreaterThanEqualOrderByChangeCountDesc(
            UUID analysisId,
            int minChangeCount
    ) {
        return jpaRepository.findByAnalysisIdAndChangeCountGreaterThanEqualOrderByChangeCountDesc(
                analysisId, minChangeCount).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<FileChurnMetrics> findByAnalysisId(UUID analysisId) {
        return jpaRepository.findByAnalysisId(analysisId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public void deleteByAnalysisId(UUID analysisId) {
        jpaRepository.deleteByAnalysisId(analysisId);
    }

    @Override
    public void deleteByPeriodEndBefore(Instant cutoff) {
        jpaRepository.deleteByPeriodEndBefore(cutoff);
    }
}
