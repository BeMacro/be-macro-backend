package com.bemacro.specification.domain.entity;

import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Root entity for Specification Analysis configuration.
 * Represents the complete analysis setup for a board/project from Jira or Azure DevOps.
 */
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

    /**
     * Jira project key (e.g., "PROJ") or Azure DevOps project name.
     */
    @Column(name = "project_key")
    private String projectKey;

    /**
     * Azure DevOps project ID (UUID format).
     */
    @Column(name = "project_id")
    private String projectId;

    /**
     * Board ID to analyze.
     */
    @Column(name = "board_id")
    private String boardId;

    /**
     * Board methodology type (scrum, kanban).
     */
    @Column(name = "board_type")
    private String boardType;

    // ═══════════════════════════════════════════════════════════════
    // AZURE DEVOPS SPECIFIC
    // ═══════════════════════════════════════════════════════════════

    /**
     * Azure DevOps team name (optional).
     * Teams scope boards, iterations, and area paths.
     */
    @Column(name = "team")
    private String team;

    /**
     * Azure DevOps area paths (optional).
     * Used to filter work items by area.
     */
    @ElementCollection
    @CollectionTable(name = "analysis_area_paths", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "area_path")
    @Builder.Default
    private List<String> areaPaths = new ArrayList<>();

    // ═══════════════════════════════════════════════════════════════
    // PHASE CONFIGURATION
    // ═══════════════════════════════════════════════════════════════

    /**
     * Backlog/Reaction time phases (ordered).
     * Optional - if empty, reaction time won't be calculated.
     */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "analysis_id_reaction")
    @OrderColumn(name = "phase_order")
    @Builder.Default
    private List<PhaseConfig> backlogPhases = new ArrayList<>();

    /**
     * In Progress/Cycle time phases (ordered).
     * At least one phase is required.
     */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "analysis_id_cycle")
    @OrderColumn(name = "phase_order")
    @Builder.Default
    private List<PhaseConfig> inProgressPhases = new ArrayList<>();

    /**
     * Statuses that represent "Done" state.
     */
    @ElementCollection
    @CollectionTable(name = "analysis_done_statuses", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "status")
    @Builder.Default
    private List<String> doneStatuses = new ArrayList<>();

    /**
     * Statuses to ignore (won't be included in metrics).
     */
    @ElementCollection
    @CollectionTable(name = "analysis_ignored_statuses", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "status")
    @Builder.Default
    private List<String> ignoredStatuses = new ArrayList<>();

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
