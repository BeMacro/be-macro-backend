package com.bemacro.specification.domain.entity;

import com.bemacro.specification.model.enums.AgileMethodology;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
import com.bemacro.specification.model.enums.PhaseType;
import com.bemacro.specification.model.enums.ReactionTimeCalculationType;
import com.bemacro.specification.model.enums.SprintFilterMode;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationAnalysis {

    private UUID id;

    private UUID datasourceId;

    private String name;

    private AnalysisPlatform platform;

    private String projectKey;

    private String projectId;

    private String boardId;

    private AgileMethodology boardType;

    @Builder.Default
    private SprintFilterMode sprintFilterMode = SprintFilterMode.ALL;

    private String sprintFilterStartId;

    private Instant sprintFilterStartDate;

    private String team;

    @Builder.Default
    private List<String> areaPaths = new ArrayList<>();

    @Setter(AccessLevel.NONE)
    @Builder.Default
    private List<PhaseConfig> phases = new ArrayList<>();

    @Builder.Default
    private List<String> doneStatuses = new ArrayList<>();

    @Builder.Default
    private List<String> ignoredStatuses = new ArrayList<>();

    @Builder.Default
    private ReactionTimeCalculationType reactionTimeCalculationType = ReactionTimeCalculationType.ISSUE_CREATION_DATE;

    private String reactionTimeCustomState;

    @Builder.Default
    private Integer planningDayGracePeriod = 1;

    @Builder.Default
    private DefectConfig defectConfig = new DefectConfig();

    @Builder.Default
    private PolicyConfig policyConfig = new PolicyConfig();

    @Builder.Default
    private SchedulerConfig schedulerConfig = new SchedulerConfig();

    @Builder.Default
    private IssueTypeConfig issueTypeConfig = new IssueTypeConfig();

    private transient List<PhaseConfig> cachedBacklogPhases;

    private transient List<PhaseConfig> cachedTodoPhases;

    private transient List<PhaseConfig> cachedInProgressPhases;

    /**
     * Replaces the full phase list and invalidates the derived-view caches
     * (getBacklogPhases/getTodoPhases/getInProgressPhases) so they don't keep
     * returning a stale filtered view computed from the previous phases.
     */
    public void setPhases(List<PhaseConfig> phases) {
        this.phases = phases;
        this.cachedBacklogPhases = null;
        this.cachedTodoPhases = null;
        this.cachedInProgressPhases = null;
    }

    public List<PhaseConfig> getBacklogPhases() {
        if (cachedBacklogPhases == null) {
            cachedBacklogPhases = phases.stream()
                .filter(p -> p.getPhaseType() == PhaseType.BACKLOG)
                .toList();
        }
        return cachedBacklogPhases;
    }

    public List<PhaseConfig> getTodoPhases() {
        if (cachedTodoPhases == null) {
            cachedTodoPhases = phases.stream()
                .filter(p -> p.getPhaseType() == PhaseType.TODO)
                .toList();
        }
        return cachedTodoPhases;
    }

    public List<PhaseConfig> getInProgressPhases() {
        if (cachedInProgressPhases == null) {
            cachedInProgressPhases = phases.stream()
                .filter(p -> p.getPhaseType() == PhaseType.IN_PROGRESS)
                .toList();
        }
        return cachedInProgressPhases;
    }

    @Builder.Default
    private AnalysisStatus status = AnalysisStatus.PENDING;

    private Instant lastSyncAt;

    private Instant lastReanalysisAt;

    private Instant nextSyncAt;

    private String lastError;

    private Integer totalIssues;

    private Integer activeIssues;

    private Instant createdAt;

    private Instant updatedAt;

    private String createdBy;
}
