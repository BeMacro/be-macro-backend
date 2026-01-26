package com.bemacro.settings.model.dto;

import com.bemacro.settings.model.command.UpdateGlobalDevelopmentSettingsCommand;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * Request DTO for updating global development settings.
 *
 * @author Omer Karabas
 */
@Data
public class UpdateGlobalDevelopmentSettingsRequest {

    // Core Threshold
    @Positive
    @Max(365)
    private Integer churnThresholdDays;

    // Work Type Multipliers
    @Min(0) @Max(2)
    private Double newWorkMultiplier;

    @Min(0) @Max(2)
    private Double refactorMultiplier;

    @Min(0) @Max(2)
    private Double churnMultiplier;

    @Min(0) @Max(2)
    private Double helpOthersMultiplier;

    // Line Impact Multipliers
    @Min(0) @Max(2)
    private Double additionMultiplier;

    @Min(0) @Max(2)
    private Double deletionMultiplier;

    // PR Size Thresholds
    @Positive @Max(1000)
    private Integer smallPrLines;

    @Positive @Max(2000)
    private Integer mediumPrMaxLines;

    @Positive @Max(10000)
    private Integer largePrLines;

    // PR Time Targets
    @Positive @Max(168)
    private Integer firstReviewTargetHours;

    @Positive @Max(168)
    private Integer mergeTimeTargetHours;

    // PR Filters
    private Boolean includeDraftPrsDefault;
    private Boolean includeClosedPrsDefault;

    // Exclusion Defaults
    private String excludedExtensionsDefault;
    private String excludedPathsDefault;

    @Positive
    private Integer maxFileSizeKbDefault;

    @Positive
    private Integer maxLinesPerFileDefault;

    private Boolean excludeMergeCommitsDefault;
    private Boolean excludeBotCommitsDefault;
    private String botPatternsDefault;

    // Scheduler
    private Boolean schedulerEnabledDefault;

    @Positive @Max(1440)
    private Integer fetchIntervalMinutes;

    @Positive @Max(168)
    private Integer reanalysisIntervalHours;

    @Positive @Max(3650)
    private Integer initialSyncDays;

    @Positive @Max(365)
    private Integer inactiveThresholdDays;

    @Positive @Max(10)
    private Integer maxRetries;

    @Positive
    private Long retryDelayMs;

    // Work Schedule
    private String timezone;
    private String workDays;

    private java.time.LocalTime workStartTime;
    private java.time.LocalTime workEndTime;
    private java.time.DayOfWeek weekStartDay;

    // Analysis Limits
    @Positive
    private Integer maxCommitsPerRun;

    @Positive @Max(1000)
    private Integer batchSize;

    // Override Permissions
    private Boolean churnThresholdOverrideAllowed;
    private Boolean workTypeMultipliersOverrideAllowed;
    private Boolean fileOperationsOverrideAllowed;
    private Boolean fileExclusionsOverrideAllowed;
    private Boolean commitExclusionsOverrideAllowed;
    private Boolean prSizeOverrideAllowed;
    private Boolean prTimeTargetsOverrideAllowed;
    private Boolean prFiltersOverrideAllowed;
    private Boolean schedulerOverrideAllowed;
    private Boolean bottleneckRulesOverrideAllowed;
    private Boolean workScheduleOverrideAllowed;

    public UpdateGlobalDevelopmentSettingsCommand toCommand(String updatedBy) {
        return UpdateGlobalDevelopmentSettingsCommand.builder()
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
                .includeDraftPrsDefault(includeDraftPrsDefault)
                .includeClosedPrsDefault(includeClosedPrsDefault)
                .excludedExtensionsDefault(excludedExtensionsDefault)
                .excludedPathsDefault(excludedPathsDefault)
                .maxFileSizeKbDefault(maxFileSizeKbDefault)
                .maxLinesPerFileDefault(maxLinesPerFileDefault)
                .excludeMergeCommitsDefault(excludeMergeCommitsDefault)
                .excludeBotCommitsDefault(excludeBotCommitsDefault)
                .botPatternsDefault(botPatternsDefault)
                .schedulerEnabledDefault(schedulerEnabledDefault)
                .fetchIntervalMinutes(fetchIntervalMinutes)
                .reanalysisIntervalHours(reanalysisIntervalHours)
                .initialSyncDays(initialSyncDays)
                .inactiveThresholdDays(inactiveThresholdDays)
                .maxRetries(maxRetries)
                .retryDelayMs(retryDelayMs)
                .timezone(timezone)
                .workDays(workDays)
                .workStartTime(workStartTime)
                .workEndTime(workEndTime)
                .weekStartDay(weekStartDay)
                .maxCommitsPerRun(maxCommitsPerRun)
                .batchSize(batchSize)
                .churnThresholdOverrideAllowed(churnThresholdOverrideAllowed)
                .workTypeMultipliersOverrideAllowed(workTypeMultipliersOverrideAllowed)
                .fileOperationsOverrideAllowed(fileOperationsOverrideAllowed)
                .fileExclusionsOverrideAllowed(fileExclusionsOverrideAllowed)
                .commitExclusionsOverrideAllowed(commitExclusionsOverrideAllowed)
                .prSizeOverrideAllowed(prSizeOverrideAllowed)
                .prTimeTargetsOverrideAllowed(prTimeTargetsOverrideAllowed)
                .prFiltersOverrideAllowed(prFiltersOverrideAllowed)
                .schedulerOverrideAllowed(schedulerOverrideAllowed)
                .bottleneckRulesOverrideAllowed(bottleneckRulesOverrideAllowed)
                .workScheduleOverrideAllowed(workScheduleOverrideAllowed)
                .updatedBy(updatedBy)
                .build();
    }
}
