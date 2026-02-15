package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.BottleneckDetectionResultRepository;
import com.bemacro.git.domain.entity.BottleneckDetectionResult;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.BottleneckDetectionResultDataAccessMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.BottleneckDetectionResultJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BottleneckDetectionResultRepositoryAdapter implements BottleneckDetectionResultRepository {

    private final BottleneckDetectionResultJpaRepository jpaRepository;
    private final BottleneckDetectionResultDataAccessMapper mapper;

    @Override
    public List<BottleneckDetectionResult> saveAll(List<BottleneckDetectionResult> results) {
        if (results == null || results.isEmpty()) return List.of();
        var entities = results.stream().map(mapper::toEntity).collect(Collectors.toList());
        var saved = jpaRepository.saveAll(entities);
        return saved.stream().map(mapper::toDomain).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteByDevelopmentAnalysisIdAndDateRange(UUID developmentAnalysisId, Instant rangeStart, Instant rangeEnd) {
        jpaRepository.deleteByDevelopmentAnalysisIdAndDateRangeStartAndDateRangeEnd(
                developmentAnalysisId, rangeStart, rangeEnd);
    }

    @Override
    public List<BottleneckDetectionResult> findByDevelopmentAnalysisIdAndDateRange(
            UUID developmentAnalysisId, Instant rangeStart, Instant rangeEnd) {
        // Use overlap query: finds results where stored range overlaps with requested range
        return jpaRepository.findByDevelopmentAnalysisIdAndDateRangeOverlap(
                        developmentAnalysisId, rangeStart, rangeEnd).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId) {
        jpaRepository.deleteByDevelopmentAnalysisId(developmentAnalysisId);
    }
}
