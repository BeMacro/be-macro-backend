package com.bemacro.specification.model.dto;

import com.bemacro.specification.model.enums.AgileMethodology;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.ReactionTimeCalculationType;
import com.bemacro.specification.model.enums.SprintFilterMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

    private String projectKey;
    private String projectId;
    private String boardId;

    private AgileMethodology boardType;

    // ═══════════════════════════════════════════════════════════════
    // SPRINT FILTER (Scrum-specific)
    // ═══════════════════════════════════════════════════════════════

    @Builder.Default
    private SprintFilterMode sprintFilterMode = SprintFilterMode.ALL;

    private String sprintFilterStartId;

    private Instant sprintFilterStartDate;

    // ═══════════════════════════════════════════════════════════════
    // AZURE DEVOPS SPECIFIC
    // ═══════════════════════════════════════════════════════════════

    private String team;

    @Builder.Default
    private List<String> areaPaths = new ArrayList<>();

    // ═══════════════════════════════════════════════════════════════
    // PHASE CONFIGURATION (Single list with PhaseType)
    // ═══════════════════════════════════════════════════════════════

    @Valid
    @Builder.Default
    private List<PhaseConfigDto> phases = new ArrayList<>();

    @NotEmpty(message = "At least one done status is required")
    private List<String> doneStatuses;

    @Builder.Default
    private List<String> ignoredStatuses = new ArrayList<>();

    // ═══════════════════════════════════════════════════════════════
    // REACTION TIME CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    @Builder.Default
    private ReactionTimeCalculationType reactionTimeCalculationType = ReactionTimeCalculationType.ISSUE_CREATION_DATE;

    private String reactionTimeCustomState;

    @Builder.Default
    private Integer planningDayGracePeriod = 1;

    // ═══════════════════════════════════════════════════════════════
    // OTHER CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    private DefectConfigDto defectConfig;
    private PolicyConfigDto policyConfig;
    private SchedulerConfigDto schedulerConfig;
    private IssueTypeConfigDto issueTypeConfig;
}
