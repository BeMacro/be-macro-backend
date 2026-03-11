package com.bemacro.specification.domain.entity;

import com.bemacro.specification.model.enums.AgileMethodology;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
import com.bemacro.specification.model.enums.PhaseType;
import com.bemacro.specification.model.enums.ReactionTimeCalculationType;
import com.bemacro.specification.model.enums.SprintFilterMode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "specification_analysis")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Column(nullable = false)
    private String name;

    // ═══════════════════════════════════════════════════════════════
    // PLATFORM CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnalysisPlatform platform;

    @Column(name = "project_key")
    private String projectKey;

    @Column(name = "project_id")
    private String projectId;

    @Column(name = "board_id")
    private String boardId;

    @Enumerated(EnumType.STRING)
    @Column(name = "board_type")
    private AgileMethodology boardType;

    // ═══════════════════════════════════════════════════════════════
    // SPRINT FILTER (Scrum-specific)
    // ═══════════════════════════════════════════════════════════════

    @Enumerated(EnumType.STRING)
    @Column(name = "sprint_filter_mode")
    @Builder.Default
    private SprintFilterMode sprintFilterMode = SprintFilterMode.ALL;

    @Column(name = "sprint_filter_start_id")
    private String sprintFilterStartId;

    @Column(name = "sprint_filter_start_date")
    private Instant sprintFilterStartDate;

    // ═══════════════════════════════════════════════════════════════
    // AZURE DEVOPS SPECIFIC
    // ═══════════════════════════════════════════════════════════════

    @Column(name = "team")
    private String team;

    @ElementCollection
    @CollectionTable(name = "analysis_area_paths", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "area_path")
    @Builder.Default
    private List<String> areaPaths = new ArrayList<>();

    // ═══════════════════════════════════════════════════════════════
    // PHASE CONFIGURATION (Single list with PhaseType)
    // ═══════════════════════════════════════════════════════════════

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "analysis_id")
    @OrderColumn(name = "phase_order")
    @Builder.Default
    private List<PhaseConfig> phases = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "analysis_done_statuses", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "status")
    @Builder.Default
    private List<String> doneStatuses = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "analysis_ignored_statuses", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "status")
    @Builder.Default
    private List<String> ignoredStatuses = new ArrayList<>();

    // ═══════════════════════════════════════════════════════════════
    // REACTION TIME CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    @Enumerated(EnumType.STRING)
    @Column(name = "reaction_time_calc_type")
    @Builder.Default
    private ReactionTimeCalculationType reactionTimeCalculationType = ReactionTimeCalculationType.ISSUE_CREATION_DATE;

    @Column(name = "reaction_time_custom_state")
    private String reactionTimeCustomState;

    @Column(name = "planning_day_grace_period")
    @Builder.Default
    private Integer planningDayGracePeriod = 1;

    // ═══════════════════════════════════════════════════════════════
    // CONFIGURATION EMBEDDABLES
    // ═══════════════════════════════════════════════════════════════

    @Embedded
    @Builder.Default
    private DefectConfig defectConfig = new DefectConfig();

    @Embedded
    @Builder.Default
    private PolicyConfig policyConfig = new PolicyConfig();

    @Embedded
    @Builder.Default
    private SchedulerConfig schedulerConfig = new SchedulerConfig();

    @Embedded
    @Builder.Default
    private IssueTypeConfig issueTypeConfig = new IssueTypeConfig();

    // ═══════════════════════════════════════════════════════════════
    // HELPER METHODS (cached to avoid repeated filtering in hot loops)
    // ═══════════════════════════════════════════════════════════════

    @Transient
    @Getter(AccessLevel.NONE)
    private transient List<PhaseConfig> cachedBacklogPhases;

    @Transient
    @Getter(AccessLevel.NONE)
    private transient List<PhaseConfig> cachedTodoPhases;

    @Transient
    @Getter(AccessLevel.NONE)
    private transient List<PhaseConfig> cachedInProgressPhases;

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

    // ═══════════════════════════════════════════════════════════════
    // SYNC STATE
    // ═══════════════════════════════════════════════════════════════

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private AnalysisStatus status = AnalysisStatus.PENDING;

    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    @Column(name = "last_reanalysis_at")
    private Instant lastReanalysisAt;

    @Column(name = "next_sync_at")
    private Instant nextSyncAt;

    @Column(name = "last_error", length = 2000)
    private String lastError;

    // ═══════════════════════════════════════════════════════════════
    // STATISTICS
    // ═══════════════════════════════════════════════════════════════

    @Column(name = "total_issues")
    private Integer totalIssues;

    @Column(name = "active_issues")
    private Integer activeIssues;

    // ═══════════════════════════════════════════════════════════════
    // METADATA
    // ═══════════════════════════════════════════════════════════════

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "created_by")
    private String createdBy;
}
