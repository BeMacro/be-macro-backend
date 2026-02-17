package com.bemacro.specification.model.dto;

import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Response DTO for Specification Analysis.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationAnalysisResponse {

    private UUID id;

    private UUID datasourceId;

    private String name;

    private AnalysisPlatform platform;

    private String projectKey;

    private String projectId;

    private String boardId;

    /**
     * Board methodology type (scrum, kanban).
     */
    private String boardType;

    // ═══════════════════════════════════════════════════════════════
    // SPRINT FILTER (Scrum-specific)
    // ═══════════════════════════════════════════════════════════════

    private String sprintFilterMode;

    private String sprintFilterStartId;

    private Instant sprintFilterStartDate;

    // ═══════════════════════════════════════════════════════════════
    // AZURE DEVOPS SPECIFIC
    // ═══════════════════════════════════════════════════════════════

    /**
     * Azure DevOps team name (optional).
     */
    private String team;

    /**
     * Azure DevOps area paths (optional).
     */
    private List<String> areaPaths;

    // ═══════════════════════════════════════════════════════════════
    // PHASE CONFIGURATION (Single list with PhaseType)
    // ═══════════════════════════════════════════════════════════════

    private List<PhaseConfigDto> phases;

    private List<String> doneStatuses;

    private List<String> ignoredStatuses;

    // ═══════════════════════════════════════════════════════════════
    // REACTION TIME CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    private String reactionTimeCalculationType;

    private String reactionTimeCustomState;

    private Integer planningDayGracePeriod;

    // ═══════════════════════════════════════════════════════════════
    // CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    private DefectConfigDto defectConfig;

    private PolicyConfigDto policyConfig;

    private SchedulerConfigDto schedulerConfig;

    private IssueTypeConfigDto issueTypeConfig;

    // ═══════════════════════════════════════════════════════════════
    // SYNC STATE
    // ═══════════════════════════════════════════════════════════════

    private AnalysisStatus status;

    private Instant lastSyncAt;

    private Instant lastReanalysisAt;

    private Instant nextSyncAt;

    private String lastError;

    // ═══════════════════════════════════════════════════════════════
    // STATISTICS
    // ═══════════════════════════════════════════════════════════════

    private Integer totalIssues;

    private Integer activeIssues;

    // ═══════════════════════════════════════════════════════════════
    // METADATA
    // ═══════════════════════════════════════════════════════════════

    private Instant createdAt;

    private Instant updatedAt;

    private String createdBy;
}
