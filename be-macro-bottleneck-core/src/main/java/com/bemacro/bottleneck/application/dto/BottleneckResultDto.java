package com.bemacro.bottleneck.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Standard format for bottleneck detection result (root cause record).
 * Modules persist this format to their own DB via BottleneckResultPersistencePort.
 * All fields align with the documented schema; modules create entities that match this format.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BottleneckResultDto {

    private UUID contextId;
    private String ruleCode;
    private String severity;
    private String rootCauseMessage;
    private String subjectType; // e.g. COMMIT, PR
    private String subjectId;
    private int affectedCount;
    private Map<String, Object> payload;
    private Instant detectedAt;
    private Instant dateRangeStart;
    private Instant dateRangeEnd;
}
