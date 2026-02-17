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
    public void deleteByAnalysisIdAndDateRange(UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        jpaRepository.deleteByDevelopmentAnalysisIdAndDateRangeStartAndDateRangeEnd(
                analysisId, rangeStart, rangeEnd);
    }

    @Override
    public List<BottleneckDetectionResult> findByAnalysisIdAndDateRange(
            UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        return jpaRepository.findByDevelopmentAnalysisIdAndDateRangeOverlap(
                        analysisId, rangeStart, rangeEnd).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteByAnalysisId(UUID analysisId) {
        jpaRepository.deleteByDevelopmentAnalysisId(analysisId);
    }
}
