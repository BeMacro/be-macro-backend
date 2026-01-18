package com.bemacro.git.domain.entity;

import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Core entity representing a Development Analysis.
 *
 * A DevelopmentAnalysis represents user's decision to analyze a specific
 * repository
 * with configured settings for metrics calculation and scheduling.
 *
 * @author Omer Karabas
 */
@Entity
@Table(name = "development_analyses")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DevelopmentAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Reference to datasource (power source for credentials/connection).
     */
    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    /**
     * Display name for this analysis (user-defined).
     */
    @Column(name = "name", nullable = false)
    private String name;

    /**
     * Optional description.
     */
    @Column(name = "description")
    private String description;

    /**
     * SCM platform type.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "platform", nullable = false)
    private SCMPlatform platform;

    /**
     * Organization/Workspace/Group name.
     */
    @Column(name = "organization", nullable = false)
    private String organization;

    /**
     * Repository full name (e.g., "owner/repo").
     */
    @Column(name = "repository_full_name", nullable = false)
    private String repositoryFullName;

    /**
     * Repository clone URL.
     */
    @Column(name = "repository_url", nullable = false)
    private String repositoryUrl;

    /**
     * Default branch to analyze.
     */
    @Column(name = "default_branch")
    private String defaultBranch;

    /**
     * Current analysis status.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private AnalysisStatus status = AnalysisStatus.PENDING;

    /**
     * Embedded analysis settings (metric multipliers, thresholds).
     * Null values inherit from GlobalAnalysisSettings.
     */
    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "legacyThresholdDays", column = @Column(name = "legacy_threshold_days")),
            @AttributeOverride(name = "churnThresholdDays", column = @Column(name = "churn_threshold_days")),
            @AttributeOverride(name = "largePrLines", column = @Column(name = "large_pr_lines")),
            @AttributeOverride(name = "reviewTimeTargetHours", column = @Column(name = "review_time_target_hours")),
            @AttributeOverride(name = "churnMultiplier", column = @Column(name = "churn_multiplier")),
            @AttributeOverride(name = "newWorkMultiplier", column = @Column(name = "new_work_multiplier")),
            @AttributeOverride(name = "refactorMultiplier", column = @Column(name = "refactor_multiplier")),
            @AttributeOverride(name = "additionMultiplier", column = @Column(name = "addition_multiplier")),
            @AttributeOverride(name = "deletionMultiplier", column = @Column(name = "deletion_multiplier"))
    })
    private AnalysisSettings settings;

    /**
     * Embedded scheduler configuration.
     */
    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "fetchIntervalMinutes", column = @Column(name = "fetch_interval_minutes")),
            @AttributeOverride(name = "reanalysisIntervalHours", column = @Column(name = "reanalysis_interval_hours")),
            @AttributeOverride(name = "initialSyncDays", column = @Column(name = "initial_sync_days")),
            @AttributeOverride(name = "schedulerEnabled", column = @Column(name = "scheduler_enabled"))
    })
    private SchedulerConfig schedulerConfig;

    /**
     * Last successful sync timestamp.
     */
    @Column(name = "last_sync_at")
    private Instant lastSyncAt;

    /**
     * Last reanalysis timestamp.
     */
    @Column(name = "last_reanalysis_at")
    private Instant lastReanalysisAt;

    /**
     * Next scheduled sync timestamp.
     */
    @Column(name = "next_sync_at")
    private Instant nextSyncAt;

    /**
     * Total commits analyzed.
     */
    @Column(name = "total_commits")
    @Builder.Default
    private Integer totalCommits = 0;

    /**
     * Total PRs analyzed.
     */
    @Column(name = "total_pull_requests")
    @Builder.Default
    private Integer totalPullRequests = 0;

    /**
     * Last error message if any.
     */
    @Column(name = "last_error")
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @Column(name = "created_by")
    private String createdBy;

    // ============ LIFECYCLE METHODS ============

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // ============ BUSINESS METHODS ============

    /**
     * Marks analysis as running.
     */
    public void startAnalysis() {
        this.status = AnalysisStatus.RUNNING;
        this.lastError = null;
    }

    /**
     * Marks analysis as completed successfully.
     */
    public void completeAnalysis(int commits, int pullRequests) {
        this.status = AnalysisStatus.COMPLETED;
        this.lastSyncAt = Instant.now();
        this.totalCommits = commits;
        this.totalPullRequests = pullRequests;
        this.lastError = null;
        calculateNextSyncTime();
    }

    /**
     * Marks analysis as failed.
     */
    public void failAnalysis(String error) {
        this.status = AnalysisStatus.FAILED;
        this.lastError = error;
    }

    /**
     * Pauses the scheduler.
     */
    public void pauseScheduler() {
        this.status = AnalysisStatus.PAUSED;
    }

    /**
     * Resumes the scheduler.
     */
    public void resumeScheduler() {
        this.status = AnalysisStatus.IDLE;
        calculateNextSyncTime();
    }

    /**
     * Calculates next sync time based on scheduler config.
     */
    private void calculateNextSyncTime() {
        if (schedulerConfig != null && schedulerConfig.getSchedulerEnabled() != null
                && schedulerConfig.getSchedulerEnabled()) {
            int intervalMinutes = schedulerConfig.getFetchIntervalMinutes() != null
                    ? schedulerConfig.getFetchIntervalMinutes()
                    : 15;
            this.nextSyncAt = Instant.now().plusSeconds(intervalMinutes * 60L);
        }
    }

    /**
     * Checks if this analysis is ready for sync.
     */
    public boolean isReadyForSync() {
        return status != AnalysisStatus.RUNNING
                && status != AnalysisStatus.PAUSED
                && (nextSyncAt == null || Instant.now().isAfter(nextSyncAt));
    }
}
