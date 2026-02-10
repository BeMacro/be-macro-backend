package com.bemacro.git.application.service.bottleneck.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

/**
 * Single bottleneck from DB: root cause + counts only.
 * No affected-PR/commit/file lists; UI uses rootCauseMessage (description) and affectedCount.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BottleneckItem {
    private BottleneckType type;
    private BottleneckSeverity severity;
    private String title;
    /** Root cause message from DB (root_cause_message). */
    private String description;
    private String target;
    private String comparison;
    private Integer affectedCount;
    /** Subject type from DB: PR | COMMIT. */
    private String subjectType;
    /** Subject id from DB when applicable. */
    private String subjectId;
}
