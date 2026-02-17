package com.bemacro.bottleneck.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Base domain entity for bottleneck detection results.
 * Modules should extend this class and add their specific fields if needed.
 * 
 * <p>This follows the Clean Architecture pattern where domain entities are
 * persistence-agnostic. Each module creates its own JPA entity in the 
 * infrastructure layer and maps to/from this domain entity.</p>
 *
 * <p>Example usage:
 * <pre>
 * public class GitBottleneckDetectionResult extends BaseBottleneckDetectionResult {
 *     // Additional git-specific fields if needed
 * }
 * </pre>
 * </p>
 *
 * @author be-macro team
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class BaseBottleneckDetectionResult {

    private UUID id;
    private UUID analysisId;
    private String ruleCode;
    private String severity;
    private String rootCauseMessage;
    private String subjectType;
    private String subjectId;
    private int affectedCount;
    private Map<String, Object> payload;
    private Instant detectedAt;
    private Instant dateRangeStart;
    private Instant dateRangeEnd;
}
