package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Persisted result of rule-based bottleneck detection for a development analysis.
 * Stored in git module's own DB; root cause shape aligns with bottleneck-core (library) types.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BottleneckDetectionResult {

    private UUID id;
    private UUID developmentAnalysisId;
    private String ruleCode;
    private String severity;
    private String rootCauseMessage;
    private String subjectType; // COMMIT | PR
    private String subjectId;
    private int affectedCount;
    private Map<String, Object> payload;
    private Instant detectedAt;
    private Instant dateRangeStart;
    private Instant dateRangeEnd;
}
