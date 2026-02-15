package com.bemacro.specification.model.dto;

import com.bemacro.specification.model.enums.AnalysisPlatform;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Request DTO for creating or updating a Specification Analysis.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationAnalysisRequest {

    @NotNull(message = "Datasource ID is required")
    private UUID datasourceId;

    @NotBlank(message = "Analysis name is required")
    private String name;

    @NotNull(message = "Platform is required")
    private AnalysisPlatform platform;

    /**
     * Jira project key or Azure DevOps project name.
     */
    private String projectKey;

    /**
     * Azure DevOps project ID.
     */
    private String projectId;

    /**
     * Board ID.
     */
    private String boardId;

    /**
     * Board methodology type (scrum, kanban).
     */
    private String boardType;

    // ═══════════════════════════════════════════════════════════════
    // AZURE DEVOPS SPECIFIC
    // ═══════════════════════════════════════════════════════════════

    /**
     * Azure DevOps team name (optional).
     * Teams scope boards, iterations, and area paths.
     */
    private String team;

    /**
     * Azure DevOps area paths (optional).
     * Used to filter work items by area.
     */
    @Builder.Default
    private List<String> areaPaths = new ArrayList<>();

    // ═══════════════════════════════════════════════════════════════
    // PHASE CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    /**
     * Backlog phases for reaction time calculation (optional).
     */
    @Valid
    @Builder.Default
    private List<PhaseConfigDto> backlogPhases = new ArrayList<>();

    /**
     * In Progress phases for cycle time calculation (required, min 1).
     */
    @Valid
    @NotEmpty(message = "At least one in-progress phase is required")
    private List<PhaseConfigDto> inProgressPhases;

    /**
     * Done statuses (required, min 1).
     */
    @NotEmpty(message = "At least one done status is required")
    private List<String> doneStatuses;

    /**
     * Ignored statuses (optional).
     */
    @Builder.Default
    private List<String> ignoredStatuses = new ArrayList<>();

    // ═══════════════════════════════════════════════════════════════
    // CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    private DefectConfigDto defectConfig;

    private PolicyConfigDto policyConfig;

    private SchedulerConfigDto schedulerConfig;

    private IssueTypeConfigDto issueTypeConfig;
}
