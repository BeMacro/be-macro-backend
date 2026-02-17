package com.bemacro.specification.infrastructure.adapter.persistence.specification;

import com.bemacro.specification.application.port.output.SpecificationBottleneckDetectionResultRepository;
import com.bemacro.specification.domain.entity.SpecificationBottleneckDetectionResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Adapter implementing SpecificationBottleneckDetectionResultRepository.
 * Converts between domain entity and JPA entity.
 *
 * @author Ömer Karabas
 */
@Repository
@RequiredArgsConstructor
public class SpecificationBottleneckDetectionResultRepositoryAdapter 
        implements SpecificationBottleneckDetectionResultRepository {

    private final SpecificationBottleneckDetectionResultJpaRepository jpaRepository;

    @Override
    public List<SpecificationBottleneckDetectionResult> saveAll(List<SpecificationBottleneckDetectionResult> results) {
        List<SpecificationBottleneckDetectionResultJpaEntity> entities = results.stream()
                .map(this::toJpaEntity)
                .collect(Collectors.toList());
        
        jpaRepository.saveAll(entities);
        return results;
    }

    @Override
    public void deleteByAnalysisIdAndDateRange(UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        jpaRepository.deleteByAnalysisIdAndDateRangeStartGreaterThanEqualAndDateRangeEndLessThanEqual(
                analysisId, rangeStart, rangeEnd);
    }

    @Override
    public List<SpecificationBottleneckDetectionResult> findByAnalysisIdAndDateRange(
            UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        return jpaRepository
                .findByAnalysisIdAndDateRangeStartGreaterThanEqualAndDateRangeEndLessThanEqual(
                        analysisId, rangeStart, rangeEnd)
                .stream()
                .map(this::toDomainEntity)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteByAnalysisId(UUID analysisId) {
        jpaRepository.deleteByAnalysisId(analysisId);
    }

    private SpecificationBottleneckDetectionResultJpaEntity toJpaEntity(SpecificationBottleneckDetectionResult domain) {
        return SpecificationBottleneckDetectionResultJpaEntity.builder()
                .id(domain.getId())
                .analysisId(domain.getAnalysisId())
                .ruleCode(domain.getRuleCode())
                .severity(domain.getSeverity())
                .rootCauseMessage(domain.getRootCauseMessage())
                .subjectType(domain.getSubjectType())
                .subjectId(domain.getSubjectId())
                .affectedCount(domain.getAffectedCount())
                .payload(domain.getPayload())
                .detectedAt(domain.getDetectedAt())
                .dateRangeStart(domain.getDateRangeStart())
                .dateRangeEnd(domain.getDateRangeEnd())
                .build();
    }

    private SpecificationBottleneckDetectionResult toDomainEntity(SpecificationBottleneckDetectionResultJpaEntity jpa) {
        return SpecificationBottleneckDetectionResult.builder()
                .id(jpa.getId())
                .analysisId(jpa.getAnalysisId())
                .ruleCode(jpa.getRuleCode())
                .severity(jpa.getSeverity())
                .rootCauseMessage(jpa.getRootCauseMessage())
                .subjectType(jpa.getSubjectType())
                .subjectId(jpa.getSubjectId())
                .affectedCount(jpa.getAffectedCount())
                .payload(jpa.getPayload())
                .detectedAt(jpa.getDetectedAt())
                .dateRangeStart(jpa.getDateRangeStart())
                .dateRangeEnd(jpa.getDateRangeEnd())
                .build();
    }
}
