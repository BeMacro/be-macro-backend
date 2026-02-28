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
     * Can be "*" for ALL_ACCESSIBLE mode.
     */
    @Column(name = "organization")
    private String organization;

    /**
     * Repository full name (e.g., "owner/repo").
     * Can be "*" for ALL_ACCESSIBLE or FILTER_BY_ORG modes.
     */
    @Column(name = "repository_full_name")
    private String repositoryFullName;

    /**
     * Repository clone URL.
     * Can be null for ALL_ACCESSIBLE or FILTER_BY_ORG modes.
     */
    @Column(name = "repository_url")
    private String repositoryUrl;
    
    /**
     * Selection mode for this analysis.
     * ALL_ACCESSIBLE, FILTER_BY_ORG, SINGLE_REPO
     */
    @Column(name = "selection_mode")
    @Builder.Default
    private String selectionMode = "SINGLE_REPO";

    /**
     * JSON array of source display info for card avatars.
     * Each item: { "name", "avatarUrl" (null for personal), "personal" }.
     * Populated at creation from SCM (org list / owner type).
     */
    @Column(name = "source_displays", length = 4096)
    private String sourceDisplays;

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
     * Embedded analysis settings (metric multipliers, thresholds, PR settings).
     * Null values inherit from GlobalAnalysisSettings.
     */
    @Embedded
    private AnalysisSettings settings;

    /**
     * Embedded exclusion configuration (file filters, path exclusions).
     * Null values inherit from GlobalAnalysisSettings.
     */
    @Embedded
    private ExclusionConfig exclusionConfig;

    /**
     * Embedded scheduler configuration.
     */
    @Embedded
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
     * Marks analysis as finished successfully.
     */
    public void completeAnalysis(int commits, int pullRequests) {
        this.status = AnalysisStatus.FINISHED;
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
     * Resets the analysis from RUNNING back to IDLE state.
     * Used when an analysis is stuck in RUNNING (e.g., server restart during sync).
     *
     * @param reason the reason for resetting (logged for debugging)
     */
    public void resetToIdle(String reason) {
        this.status = AnalysisStatus.IDLE;
        this.lastError = reason;
        calculateNextSyncTime();
    }

    /**
     * Hard-resets the analysis back to PENDING state.
     * Clears all timestamps, counters, and error fields.
     * Used after wiping accumulated data so the user can re-sync from scratch.
     */
    public void resetToPending() {
        this.status = AnalysisStatus.PENDING;
        this.lastSyncAt = null;
        this.lastReanalysisAt = null;
        this.nextSyncAt = null;
        this.totalCommits = 0;
        this.totalPullRequests = 0;
        this.lastError = null;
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
