package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.BottleneckDetectionResult;
import com.bemacro.git.infrastructure.adapter.persistence.entity.BottleneckDetectionResultJpaEntity;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class BottleneckDetectionResultDataAccessMapper {

    public BottleneckDetectionResult toDomain(BottleneckDetectionResultJpaEntity entity) {
        if (entity == null) return null;
        return BottleneckDetectionResult.builder()
                .id(entity.getId())
                .developmentAnalysisId(entity.getDevelopmentAnalysisId())
                .ruleCode(entity.getRuleCode())
                .severity(entity.getSeverity())
                .rootCauseMessage(entity.getRootCauseMessage())
                .subjectType(entity.getSubjectType())
                .subjectId(entity.getSubjectId())
                .affectedCount(entity.getAffectedCount())
                .payload(entity.getPayload())
                .detectedAt(entity.getDetectedAt())
                .dateRangeStart(entity.getDateRangeStart())
                .dateRangeEnd(entity.getDateRangeEnd())
                .build();
    }

    public BottleneckDetectionResultJpaEntity toEntity(BottleneckDetectionResult domain) {
        if (domain == null) return null;
        return BottleneckDetectionResultJpaEntity.builder()
                .id(domain.getId() != null ? domain.getId() : UUID.randomUUID())
                .developmentAnalysisId(domain.getDevelopmentAnalysisId())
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
}
