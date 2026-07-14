package com.bemacro.git.domain.entity;

import com.bemacro.git.domain.entity.settings.*;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Global defaults for Development Analysis Settings.
 * Aggregates separate settings entities.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalDevelopmentAnalysisSettings {

    private UUID id;

    private EfficiencySettings efficiencySettings;

    private PrSettings prSettings;

    private ExclusionSettings exclusionSettings;

    private SchedulerSettings schedulerSettings;

    private WorkScheduleSettings workScheduleSettings;

    @Builder.Default
    private int maxCommitsPerRun = 5000;

    @Builder.Default
    private int batchSize = 100;

    @Builder.Default
    private boolean churnThresholdOverrideAllowed = true;

    @Builder.Default
    private boolean workTypeMultipliersOverrideAllowed = true;

    @Builder.Default
    private boolean fileOperationsOverrideAllowed = true;

    @Builder.Default
    private boolean fileExclusionsOverrideAllowed = true;

    @Builder.Default
    private boolean commitExclusionsOverrideAllowed = true;

    @Builder.Default
    private boolean prSizeOverrideAllowed = true;

    @Builder.Default
    private boolean prTimeTargetsOverrideAllowed = true;

    @Builder.Default
    private boolean prFiltersOverrideAllowed = true;

    @Builder.Default
    private boolean schedulerOverrideAllowed = true;

    @Builder.Default
    private boolean bottleneckRulesOverrideAllowed = true;

    @Builder.Default
    private boolean workScheduleOverrideAllowed = true;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();

    private String updatedBy;

    public static GlobalDevelopmentAnalysisSettings createDefault() {
        return GlobalDevelopmentAnalysisSettings.builder()
                .efficiencySettings(new EfficiencySettings()) // Populate defaults if needed
                .prSettings(new PrSettings())
                .exclusionSettings(new ExclusionSettings())
                .schedulerSettings(new SchedulerSettings())
                .workScheduleSettings(new WorkScheduleSettings())
                .build();
    }

    /**
     * Converts to ExclusionConfig for default usage.
     */
    public ExclusionConfig toExclusionConfig() {
        if (exclusionSettings == null) {
            return ExclusionConfig.empty();
        }
        return ExclusionConfig.builder()
                .excludedExtensions(exclusionSettings.getExcludedExtensions())
                .excludedPaths(exclusionSettings.getExcludedPaths())
                .maxFileSizeKb(exclusionSettings.getMaxFileSizeKb())
                .maxLinesPerFile(exclusionSettings.getMaxLinesPerFile())
                .excludeMergeCommits(exclusionSettings.getExcludeMergeCommits())
                .excludeBotCommits(exclusionSettings.getExcludeBotCommits())
                .botPatterns(exclusionSettings.getBotPatterns())
                .build();
    }

    /**
     * Converts global settings to AnalysisSettings (efficiency + PR + limits).
     * Used when creating an analysis without explicit settings (defaults from migration/global).
     */
    public AnalysisSettings toAnalysisSettings() {
        Integer churnDays = efficiencySettings != null ? efficiencySettings.getChurnThresholdDays() : 21;
        return AnalysisSettings.builder()
                .churnThresholdDays(churnDays)
                .newWorkMultiplier(efficiencySettings != null ? efficiencySettings.getNewWorkMultiplier() : 1.0)
                .refactorMultiplier(efficiencySettings != null ? efficiencySettings.getRefactorMultiplier() : 0.8)
                .churnMultiplier(efficiencySettings != null ? efficiencySettings.getChurnMultiplier() : 0.7)
                .helpOthersMultiplier(efficiencySettings != null ? efficiencySettings.getHelpOthersMultiplier() : 1.1)
                .additionMultiplier(efficiencySettings != null ? efficiencySettings.getAdditionMultiplier() : 1.0)
                .deletionMultiplier(efficiencySettings != null ? efficiencySettings.getDeletionMultiplier() : 0.5)
                .smallPrLines(prSettings != null ? prSettings.getSmallPrLines() : 50)
                .mediumPrMaxLines(prSettings != null ? prSettings.getMediumPrMaxLines() : 200)
                .largePrLines(prSettings != null ? prSettings.getLargePrLines() : 400)
                .firstReviewTargetHours(prSettings != null ? prSettings.getFirstReviewTargetHours() : 4)
                .mergeTimeTargetHours(prSettings != null ? prSettings.getMergeTimeTargetHours() : 24)
                .includeDraftPrs(prSettings != null ? prSettings.getIncludeDraftPrs() : false)
                .includeClosedPrs(prSettings != null ? prSettings.getIncludeClosedPrs() : true)
                .maxCommitsPerRun(maxCommitsPerRun)
                .batchSize(batchSize)
                .build();
    }

    /**
     * Converts global scheduler settings to SchedulerConfig.
     * Used when creating an analysis without explicit scheduler config.
     */
    public SchedulerConfig toSchedulerConfig() {
        if (schedulerSettings == null) {
            return SchedulerConfig.defaults();
        }
        return SchedulerConfig.builder()
                .schedulerEnabled(schedulerSettings.getSchedulerEnabled())
                .fetchIntervalMinutes(schedulerSettings.getFetchIntervalMinutes())
                .reanalysisIntervalHours(schedulerSettings.getReanalysisIntervalHours())
                .initialSyncDays(schedulerSettings.getInitialSyncDays())
                .inactiveThresholdDays(schedulerSettings.getInactiveThresholdDays())
                .maxRetries(schedulerSettings.getMaxRetries())
                .retryDelayMs(schedulerSettings.getRetryDelayMs())
                .build();
    }

    /**
     * Builds full snapshot for widgets/calculations when analysis has no overrides.
     * Used as fallback when analysis settings/exclusion/scheduler are null.
     */
    public DevelopmentAnalysisSettingsSnapshot toSettingsSnapshot() {
        AnalysisSettings as = toAnalysisSettings();
        ExclusionConfig ec = toExclusionConfig();
        SchedulerConfig sched = toSchedulerConfig();
        return DevelopmentAnalysisSettingsSnapshot.builder()
                .churnThresholdDays(as.getChurnThresholdDays() != null ? as.getChurnThresholdDays() : 21)
                .newWorkMultiplier(as.getNewWorkMultiplier() != null ? as.getNewWorkMultiplier() : 1.0)
                .refactorMultiplier(as.getRefactorMultiplier() != null ? as.getRefactorMultiplier() : 0.8)
                .churnMultiplier(as.getChurnMultiplier() != null ? as.getChurnMultiplier() : 0.7)
                .helpOthersMultiplier(as.getHelpOthersMultiplier() != null ? as.getHelpOthersMultiplier() : 1.1)
                .additionMultiplier(as.getAdditionMultiplier() != null ? as.getAdditionMultiplier() : 1.0)
                .deletionMultiplier(as.getDeletionMultiplier() != null ? as.getDeletionMultiplier() : 0.5)
                .smallPrLines(as.getSmallPrLines() != null ? as.getSmallPrLines() : 50)
                .mediumPrMaxLines(as.getMediumPrMaxLines() != null ? as.getMediumPrMaxLines() : 200)
                .largePrLines(as.getLargePrLines() != null ? as.getLargePrLines() : 400)
                .firstReviewTargetHours(as.getFirstReviewTargetHours() != null ? as.getFirstReviewTargetHours() : 4)
                .mergeTimeTargetHours(as.getMergeTimeTargetHours() != null ? as.getMergeTimeTargetHours() : 24)
                .includeDraftPrs(Boolean.TRUE.equals(as.getIncludeDraftPrs()))
                .includeClosedPrs(Boolean.TRUE.equals(as.getIncludeClosedPrs()))
                .excludedExtensions(ec.getExcludedExtensions() != null ? ec.getExcludedExtensions() : "")
                .excludedPaths(ec.getExcludedPaths() != null ? ec.getExcludedPaths() : "")
                .maxFileSizeKb(ec.getMaxFileSizeKb() != null ? ec.getMaxFileSizeKb() : 1024)
                .maxLinesPerFile(ec.getMaxLinesPerFile() != null ? ec.getMaxLinesPerFile() : 10000)
                .excludeMergeCommits(Boolean.TRUE.equals(ec.getExcludeMergeCommits()))
                .excludeBotCommits(Boolean.TRUE.equals(ec.getExcludeBotCommits()))
                .botPatterns(ec.getBotPatterns() != null ? ec.getBotPatterns() : "")
                .schedulerEnabled(Boolean.TRUE.equals(sched.getSchedulerEnabled()))
                .fetchIntervalMinutes(sched.getFetchIntervalMinutes() != null ? sched.getFetchIntervalMinutes() : 15)
                .reanalysisIntervalHours(sched.getReanalysisIntervalHours() != null ? sched.getReanalysisIntervalHours() : 24)
                .initialSyncDays(sched.getInitialSyncDays() != null ? sched.getInitialSyncDays() : 730)
                .inactiveThresholdDays(sched.getInactiveThresholdDays() != null ? sched.getInactiveThresholdDays() : 30)
                .maxRetries(sched.getMaxRetries() != null ? sched.getMaxRetries() : 3)
                .retryDelayMs(sched.getRetryDelayMs() != null ? sched.getRetryDelayMs() : 60000L)
                .maxCommitsPerRun(as.getMaxCommitsPerRun() != null ? as.getMaxCommitsPerRun() : 5000)
                .batchSize(as.getBatchSize() != null ? as.getBatchSize() : 100)
                .build();
    }
}
