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
 * Work Type Classification Logic (based on churnThresholdDays):
 * - If file/line was modified within threshold by SAME author = CHURN
 * - If file/line was modified within threshold by DIFFERENT author =
 * HELP_OTHERS
 * - If file/line was modified BEFORE threshold = REFACTOR
 * - If file is NEW = NEW_WORK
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

    // ============ CORE THRESHOLD ============

    /**
     * Churn/Refactor threshold in days.
     * Single threshold for work type classification.
     */
    @Column(name = "churn_threshold_days", nullable = false)
    @Builder.Default
    private int churnThresholdDays = 21;

    // ============ WORK TYPE MULTIPLIERS ============

    /**
     * New work multiplier.
     */
    @Column(name = "new_work_multiplier", nullable = false)
    @Builder.Default
    private double newWorkMultiplier = 1.0;

    /**
     * Refactor multiplier (code modified beyond threshold).
     */
    @Column(name = "refactor_multiplier", nullable = false)
    @Builder.Default
    private double refactorMultiplier = 0.8;

    /**
     * Churn multiplier (code modified within threshold by same author).
     */
    @Column(name = "churn_multiplier", nullable = false)
    @Builder.Default
    private double churnMultiplier = 0.7;

    /**
     * Help others multiplier (code modified within threshold by different author).
     */
    @Column(name = "help_others_multiplier", nullable = false)
    @Builder.Default
    private double helpOthersMultiplier = 1.1;

    // ============ LINE WEIGHT MULTIPLIERS ============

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

    // ============ PR SIZE THRESHOLDS ============

    /**
     * Small PR threshold in lines.
     */
    @Column(name = "small_pr_lines", nullable = false)
    @Builder.Default
    private int smallPrLines = 50;

    /**
     * Medium PR max threshold in lines.
     */
    @Column(name = "medium_pr_max_lines", nullable = false)
    @Builder.Default
    private int mediumPrMaxLines = 200;

    /**
     * Large PR threshold in lines.
     */
    @Column(name = "large_pr_lines", nullable = false)
    @Builder.Default
    private int largePrLines = 400;

    // ============ PR TIME TARGETS ============

    /**
     * First review target in hours.
     */
    @Column(name = "first_review_target_hours", nullable = false)
    @Builder.Default
    private int firstReviewTargetHours = 4;

    /**
     * Merge time target in hours.
     */
    @Column(name = "merge_time_target_hours", nullable = false)
    @Builder.Default
    private int mergeTimeTargetHours = 24;

    // ============ PR FILTERS ============

    /**
     * Include draft PRs in analysis by default.
     */
    @Column(name = "include_draft_prs_default", nullable = false)
    @Builder.Default
    private boolean includeDraftPrsDefault = false;

    /**
     * Include closed (not merged) PRs in analysis by default.
     */
    @Column(name = "include_closed_prs_default", nullable = false)
    @Builder.Default
    private boolean includeClosedPrsDefault = true;

    // ============ EXCLUSION DEFAULTS ============

    /**
     * Default excluded file extensions.
     */
    @Column(name = "excluded_extensions_default", length = 1000, nullable = false)
    @Builder.Default
    private String excludedExtensionsDefault = ".min.js,.min.css,.lock,.svg,.png,.jpg,.jpeg,.gif,.ico,.woff,.woff2,.ttf,.eot,.map,.pdf";

    /**
     * Default excluded paths.
     */
    @Column(name = "excluded_paths_default", length = 2000, nullable = false)
    @Builder.Default
    private String excludedPathsDefault = "node_modules/,vendor/,dist/,build/,.git/,__pycache__/,.idea/,.vscode/,target/,bin/,obj/";

    /**
     * Default max file size in KB.
     */
    @Column(name = "max_file_size_kb_default", nullable = false)
    @Builder.Default
    private int maxFileSizeKbDefault = 1024;

    /**
     * Default max lines per file.
     */
    @Column(name = "max_lines_per_file_default", nullable = false)
    @Builder.Default
    private int maxLinesPerFileDefault = 10000;

    /**
     * Exclude merge commits by default.
     */
    @Column(name = "exclude_merge_commits_default", nullable = false)
    @Builder.Default
    private boolean excludeMergeCommitsDefault = false;

    /**
     * Exclude bot commits by default.
     */
    @Column(name = "exclude_bot_commits_default", nullable = false)
    @Builder.Default
    private boolean excludeBotCommitsDefault = true;

    /**
     * Default bot patterns.
     */
    @Column(name = "bot_patterns_default", length = 500, nullable = false)
    @Builder.Default
    private String botPatternsDefault = "dependabot,renovate,github-actions,semantic-release,snyk-bot,greenkeeper";

    // ============ SCHEDULER DEFAULTS ============

    /**
     * Whether scheduler is enabled by default.
     */
    @Column(name = "scheduler_enabled_default", nullable = false)
    @Builder.Default
    private boolean schedulerEnabledDefault = true;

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
     * Default inactive threshold in days.
     */
    @Column(name = "inactive_threshold_days", nullable = false)
    @Builder.Default
    private int inactiveThresholdDays = 30;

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

    // ============ ANALYSIS LIMITS ============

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

    // ============ OVERRIDE PERMISSIONS ============
    // Controls whether individual analyses can override global settings

    // Efficiency Settings
    /**
     * Allow per-analysis override of churn threshold.
     */
    @Column(name = "churn_threshold_override_allowed", nullable = false)
    @Builder.Default
    private boolean churnThresholdOverrideAllowed = true;

    /**
     * Allow per-analysis override of work type multipliers.
     */
    @Column(name = "work_type_multipliers_override_allowed", nullable = false)
    @Builder.Default
    private boolean workTypeMultipliersOverrideAllowed = true;

    /**
     * Allow per-analysis override of file operations multipliers.
     */
    @Column(name = "file_operations_override_allowed", nullable = false)
    @Builder.Default
    private boolean fileOperationsOverrideAllowed = true;

    // Exclusions Settings
    /**
     * Allow per-analysis override of file exclusions (extensions, paths, size limits).
     */
    @Column(name = "file_exclusions_override_allowed", nullable = false)
    @Builder.Default
    private boolean fileExclusionsOverrideAllowed = true;

    /**
     * Allow per-analysis override of commit exclusions (merge, bot commits).
     */
    @Column(name = "commit_exclusions_override_allowed", nullable = false)
    @Builder.Default
    private boolean commitExclusionsOverrideAllowed = true;

    // PR Settings
    /**
     * Allow per-analysis override of PR size thresholds.
     */
    @Column(name = "pr_size_override_allowed", nullable = false)
    @Builder.Default
    private boolean prSizeOverrideAllowed = true;

    /**
     * Allow per-analysis override of PR time targets.
     */
    @Column(name = "pr_time_targets_override_allowed", nullable = false)
    @Builder.Default
    private boolean prTimeTargetsOverrideAllowed = true;

    /**
     * Allow per-analysis override of PR filters (draft, closed).
     */
    @Column(name = "pr_filters_override_allowed", nullable = false)
    @Builder.Default
    private boolean prFiltersOverrideAllowed = true;

    // Scheduler Settings
    /**
     * Allow per-analysis override of scheduler settings.
     * Note: If schedulerEnabledDefault is false, the entire scheduler step is skipped.
     */
    @Column(name = "scheduler_override_allowed", nullable = false)
    @Builder.Default
    private boolean schedulerOverrideAllowed = true;

    /**
     * Allow per-analysis override of bottleneck rules (atomic rules).
     */
    @Column(name = "bottleneck_rules_override_allowed", nullable = false)
    @Builder.Default
    private boolean bottleneckRulesOverrideAllowed = true;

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
                .churnThresholdDays(churnThresholdDays)
                .newWorkMultiplier(newWorkMultiplier)
                .refactorMultiplier(refactorMultiplier)
                .churnMultiplier(churnMultiplier)
                .helpOthersMultiplier(helpOthersMultiplier)
                .additionMultiplier(additionMultiplier)
                .deletionMultiplier(deletionMultiplier)
                .smallPrLines(smallPrLines)
                .mediumPrMaxLines(mediumPrMaxLines)
                .largePrLines(largePrLines)
                .firstReviewTargetHours(firstReviewTargetHours)
                .mergeTimeTargetHours(mergeTimeTargetHours)
                .includeDraftPrs(includeDraftPrsDefault)
                .includeClosedPrs(includeClosedPrsDefault)
                .build();
    }

    /**
     * Converts to ExclusionConfig for default usage.
     */
    public ExclusionConfig toExclusionConfig() {
        return ExclusionConfig.builder()
                .excludedExtensions(excludedExtensionsDefault)
                .excludedPaths(excludedPathsDefault)
                .maxFileSizeKb(maxFileSizeKbDefault)
                .maxLinesPerFile(maxLinesPerFileDefault)
                .excludeMergeCommits(excludeMergeCommitsDefault)
                .excludeBotCommits(excludeBotCommitsDefault)
                .botPatterns(botPatternsDefault)
                .build();
    }

    /**
     * Converts to SchedulerConfig for pre-filling wizard.
     */
    public SchedulerConfig toSchedulerConfig() {
        return SchedulerConfig.builder()
                .schedulerEnabled(schedulerEnabledDefault)
                .fetchIntervalMinutes(fetchIntervalMinutes)
                .reanalysisIntervalHours(reanalysisIntervalHours)
                .initialSyncDays(initialSyncDays)
                .inactiveThresholdDays(inactiveThresholdDays)
                .maxRetries(maxRetries)
                .retryDelayMs(retryDelayMs)
                .build();
    }
}
