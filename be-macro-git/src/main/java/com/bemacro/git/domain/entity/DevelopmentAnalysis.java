package com.bemacro.git.domain.entity;

import com.bemacro.git.domain.valueobject.constants.AnalysisStatus;
import com.bemacro.git.domain.valueobject.constants.SCMPlatform;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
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
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DevelopmentAnalysis {

    private UUID id;

    /**
     * Reference to datasource (power source for credentials/connection).
     */
    private UUID datasourceId;

    /**
     * Display name for this analysis (user-defined).
     */
    private String name;

    /**
     * Optional description.
     */
    private String description;

    /**
     * SCM platform type.
     */
    private SCMPlatform platform;

    /**
     * Organization/Workspace/Group name (display convenience field).
     */
    private String organization;

    /**
     * Repository full name (e.g., "owner/repo"). Each analysis = 1 repository.
     */
    private String repositoryFullName;

    /**
     * Repository clone URL.
     */
    private String repositoryUrl;

    /**
     * JSON array of source display info for card avatars.
     * Each item: { "name", "avatarUrl" (null for personal), "personal" }.
     * Populated at creation from SCM (org list / owner type).
     */
    private String sourceDisplays;

    /**
     * Current analysis status.
     */
    @Builder.Default
    private AnalysisStatus status = AnalysisStatus.PENDING;

    /**
     * Embedded analysis settings (metric multipliers, thresholds, PR settings).
     * Null values inherit from GlobalAnalysisSettings.
     */
    private AnalysisSettings settings;

    /**
     * Embedded exclusion configuration (file filters, path exclusions).
     * Null values inherit from GlobalAnalysisSettings.
     */
    private ExclusionConfig exclusionConfig;

    /**
     * Embedded scheduler configuration.
     */
    private SchedulerConfig schedulerConfig;

    /**
     * Last successful sync timestamp.
     */
    private Instant lastSyncAt;

    /**
     * Last reanalysis timestamp.
     */
    private Instant lastReanalysisAt;

    /**
     * Next scheduled sync timestamp.
     */
    private Instant nextSyncAt;

    /**
     * Total commits analyzed.
     */
    @Builder.Default
    private Integer totalCommits = 0;

    /**
     * Total PRs analyzed.
     */
    @Builder.Default
    private Integer totalPullRequests = 0;

    /**
     * Last error message if any.
     */
    private String lastError;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();

    private String createdBy;

    /**
     * Rule configurations specific to this analysis (overrides global settings).
     */
    @Builder.Default
    private List<DevelopmentAnalysisRuleConfig> ruleConfigs = new ArrayList<>();

    // ============ LIFECYCLE METHODS ============

    public void onUpdate() {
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