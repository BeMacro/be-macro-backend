package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Global defaults for Development Analysis Settings.
 * Admin-managed, organization-wide defaults.
 * Individual DevelopmentAnalysis can override these values.
 *
 * This is a singleton table - only one row should exist.
 *
 * @author Omer Karabas
 */
@Entity
@Table(name = "global_analysis_settings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalAnalysisSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // ============ THRESHOLDS ============

    /**
     * Legacy code threshold in days.
     */
    @Column(name = "legacy_threshold_days", nullable = false)
    @Builder.Default
    private int legacyThresholdDays = 90;

    /**
     * Churn threshold in days.
     */
    @Column(name = "churn_threshold_days", nullable = false)
    @Builder.Default
    private int churnThresholdDays = 21;

    /**
     * Large PR threshold in lines.
     */
    @Column(name = "large_pr_lines", nullable = false)
    @Builder.Default
    private int largePrLines = 400;

    /**
     * Review time target in hours.
     */
    @Column(name = "review_time_target_hours", nullable = false)
    @Builder.Default
    private int reviewTimeTargetHours = 24;

    // ============ IMPACT/EFFORT MULTIPLIERS ============

    /**
     * Churn multiplier.
     */
    @Column(name = "churn_multiplier", nullable = false)
    @Builder.Default
    private double churnMultiplier = 0.7;

    /**
     * New work multiplier.
     */
    @Column(name = "new_work_multiplier", nullable = false)
    @Builder.Default
    private double newWorkMultiplier = 1.0;

    /**
     * Refactor multiplier.
     */
    @Column(name = "refactor_multiplier", nullable = false)
    @Builder.Default
    private double refactorMultiplier = 0.8;

    /**
     * Addition multiplier.
     */
    @Column(name = "addition_multiplier", nullable = false)
    @Builder.Default
    private double additionMultiplier = 1.0;

    /**
     * Deletion multiplier.
     */
    @Column(name = "deletion_multiplier", nullable = false)
    @Builder.Default
    private double deletionMultiplier = 0.5;

    // ============ SCHEDULER DEFAULTS ============

    /**
     * Default fetch interval in minutes.
     */
    @Column(name = "fetch_interval_minutes", nullable = false)
    @Builder.Default
    private int fetchIntervalMinutes = 15;

    /**
     * Default reanalysis interval in hours.
     */
    @Column(name = "reanalysis_interval_hours", nullable = false)
    @Builder.Default
    private int reanalysisIntervalHours = 24;

    /**
     * Default initial sync days (how far back on first sync).
     */
    @Column(name = "initial_sync_days", nullable = false)
    @Builder.Default
    private int initialSyncDays = 730; // 2 years

    /**
     * Default max retries on failure.
     */
    @Column(name = "max_retries", nullable = false)
    @Builder.Default
    private int maxRetries = 3;

    /**
     * Default retry delay in milliseconds.
     */
    @Column(name = "retry_delay_ms", nullable = false)
    @Builder.Default
    private long retryDelayMs = 60000; // 1 minute

    /**
     * Whether scheduler is enabled by default.
     */
    @Column(name = "scheduler_enabled_default", nullable = false)
    @Builder.Default
    private boolean schedulerEnabledDefault = true;

    // ============ ANALYSIS DEFAULTS ============

    /**
     * Maximum commits to process per run.
     */
    @Column(name = "max_commits_per_run", nullable = false)
    @Builder.Default
    private int maxCommitsPerRun = 5000;

    /**
     * Batch size for commit processing.
     */
    @Column(name = "batch_size", nullable = false)
    @Builder.Default
    private int batchSize = 100;

    /**
     * Maximum file size in MB for blame analysis.
     */
    @Column(name = "max_file_size_mb", nullable = false)
    @Builder.Default
    private int maxFileSizeMb = 10;

    // ============ METADATA ============

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();

    @Column(name = "updated_by")
    private String updatedBy;

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // ============ FACTORY METHODS ============

    /**
     * Creates default global settings with all default values.
     */
    public static GlobalAnalysisSettings createDefault() {
        return GlobalAnalysisSettings.builder().build();
    }

    // ============ CONVERSION METHODS ============

    /**
     * Converts to AnalysisSettings for default usage.
     */
    public AnalysisSettings toAnalysisSettings() {
        return AnalysisSettings.builder()
                .legacyThresholdDays(legacyThresholdDays)
                .churnThresholdDays(churnThresholdDays)
                .largePrLines(largePrLines)
                .reviewTimeTargetHours(reviewTimeTargetHours)
                .churnMultiplier(churnMultiplier)
                .newWorkMultiplier(newWorkMultiplier)
                .refactorMultiplier(refactorMultiplier)
                .additionMultiplier(additionMultiplier)
                .deletionMultiplier(deletionMultiplier)
                .build();
    }

    /**
     * Converts to SchedulerConfig for pre-filling wizard.
     */
    public SchedulerConfig toSchedulerConfig() {
        return SchedulerConfig.builder()
                .fetchIntervalMinutes(fetchIntervalMinutes)
                .reanalysisIntervalHours(reanalysisIntervalHours)
                .initialSyncDays(initialSyncDays)
                .schedulerEnabled(schedulerEnabledDefault)
                .maxRetries(maxRetries)
                .retryDelayMs(retryDelayMs)
                .build();
    }
}
