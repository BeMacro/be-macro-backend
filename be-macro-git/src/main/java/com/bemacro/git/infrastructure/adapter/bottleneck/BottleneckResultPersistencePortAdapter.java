package com.bemacro.git.infrastructure.adapter.bottleneck;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.port.output.BottleneckResultPersistencePort;
import com.bemacro.git.application.port.output.BottleneckDetectionResultRepository;
import com.bemacro.git.domain.entity.BottleneckDetectionResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Git module's implementation of core's BottleneckResultPersistencePort.
 * Persists standard-format results to git's own DB (bottleneck_detection_results).
 */
@Component
@RequiredArgsConstructor
public class BottleneckResultPersistencePortAdapter implements BottleneckResultPersistencePort {

    private final BottleneckDetectionResultRepository repository;

    @Override
    public void save(UUID contextId, Instant rangeStart, Instant rangeEnd, List<BottleneckResultDto> results) {
        if (results == null || results.isEmpty()) return;
        List<BottleneckDetectionResult> domain = results.stream()
                .map(dto -> toDomain(contextId, dto, rangeStart, rangeEnd))
                .collect(Collectors.toList());
        repository.saveAll(domain);
    }

    @Override
    public List<BottleneckResultDto> findByContextAndDateRange(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        List<BottleneckDetectionResult> list = repository.findByDevelopmentAnalysisIdAndDateRange(contextId, rangeStart, rangeEnd);
        return list.stream().map(this::toDto).collect(Collectors.toList());
    }

    @Override
    public void deleteByContextAndDateRange(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        repository.deleteByDevelopmentAnalysisIdAndDateRange(contextId, rangeStart, rangeEnd);
    }

    private BottleneckDetectionResult toDomain(UUID contextId, BottleneckResultDto dto, Instant rangeStart, Instant rangeEnd) {
        return BottleneckDetectionResult.builder()
                .developmentAnalysisId(contextId)
                .ruleCode(dto.getRuleCode())
                .severity(dto.getSeverity())
                .rootCauseMessage(dto.getRootCauseMessage())
                .subjectType(dto.getSubjectType())
                .subjectId(dto.getSubjectId())
                .affectedCount(dto.getAffectedCount())
                .payload(dto.getPayload())
                .detectedAt(dto.getDetectedAt() != null ? dto.getDetectedAt() : Instant.now())
                .dateRangeStart(rangeStart)
                .dateRangeEnd(rangeEnd)
                .build();
    }

    private BottleneckResultDto toDto(BottleneckDetectionResult r) {
        return BottleneckResultDto.builder()
                .contextId(r.getDevelopmentAnalysisId())
                .ruleCode(r.getRuleCode())
                .severity(r.getSeverity())
                .rootCauseMessage(r.getRootCauseMessage())
                .subjectType(r.getSubjectType())
                .subjectId(r.getSubjectId())
                .affectedCount(r.getAffectedCount())
                .payload(r.getPayload())
                .detectedAt(r.getDetectedAt())
                .dateRangeStart(r.getDateRangeStart())
                .dateRangeEnd(r.getDateRangeEnd())
                .build();
    }
}
