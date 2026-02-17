package com.bemacro.specification.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Persisted result of bottleneck detection for a specification analysis.
 * Stored in specification module's own DB; enables historical data and trend analysis.
 *
 * @author Ömer Karabas
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationBottleneckDetectionResult {

    private UUID id;
    private UUID analysisId;
    private String ruleCode;
    private String severity;
    private String rootCauseMessage;
    private String subjectType; // ITEM | ANALYSIS
    private String subjectId;
    private int affectedCount;
    private Map<String, Object> payload;
    private Instant detectedAt;
    private Instant dateRangeStart;
    private Instant dateRangeEnd;
}
