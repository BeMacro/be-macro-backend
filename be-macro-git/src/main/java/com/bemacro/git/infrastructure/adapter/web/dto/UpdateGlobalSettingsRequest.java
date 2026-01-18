package com.bemacro.git.infrastructure.adapter.web.dto;

import com.bemacro.git.application.port.input.GlobalSettingsUseCase.UpdateGlobalSettingsCommand;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * Request DTO for updating global settings.
 *
 * @author Omer Karabas
 */
@Data
public class UpdateGlobalSettingsRequest {

    // Thresholds
    @Positive
    @Max(365)
    private Integer legacyThresholdDays;

    @Positive
    @Max(90)
    private Integer churnThresholdDays;

    @Positive
    @Max(10000)
    private Integer largePrLines;

    @Positive
    @Max(168) // 1 week
    private Integer reviewTimeTargetHours;

    // Multipliers
    @Min(0)
    @Max(2)
    private Double churnMultiplier;

    @Min(0)
    @Max(2)
    private Double newWorkMultiplier;

    @Min(0)
    @Max(2)
    private Double refactorMultiplier;

    @Min(0)
    @Max(2)
    private Double additionMultiplier;

    @Min(0)
    @Max(2)
    private Double deletionMultiplier;

    // Scheduler
    @Positive
    @Max(1440) // 24 hours
    private Integer fetchIntervalMinutes;

    @Positive
    @Max(168) // 1 week
    private Integer reanalysisIntervalHours;

    @Positive
    @Max(3650) // 10 years
    private Integer initialSyncDays;

    @Positive
    @Max(10)
    private Integer maxRetries;

    @Positive
    private Long retryDelayMs;

    private Boolean schedulerEnabledDefault;

    // Analysis
    @Positive
    private Integer maxCommitsPerRun;

    @Positive
    @Max(1000)
    private Integer batchSize;

    @Positive
    @Max(100)
    private Integer maxFileSizeMb;

    public UpdateGlobalSettingsCommand toCommand(String updatedBy) {
        return UpdateGlobalSettingsCommand.builder()
                .legacyThresholdDays(legacyThresholdDays)
                .churnThresholdDays(churnThresholdDays)
                .largePrLines(largePrLines)
                .reviewTimeTargetHours(reviewTimeTargetHours)
                .churnMultiplier(churnMultiplier)
                .newWorkMultiplier(newWorkMultiplier)
                .refactorMultiplier(refactorMultiplier)
                .additionMultiplier(additionMultiplier)
                .deletionMultiplier(deletionMultiplier)
                .fetchIntervalMinutes(fetchIntervalMinutes)
                .reanalysisIntervalHours(reanalysisIntervalHours)
                .initialSyncDays(initialSyncDays)
                .maxRetries(maxRetries)
                .retryDelayMs(retryDelayMs)
                .schedulerEnabledDefault(schedulerEnabledDefault)
                .maxCommitsPerRun(maxCommitsPerRun)
                .batchSize(batchSize)
                .maxFileSizeMb(maxFileSizeMb)
                .updatedBy(updatedBy)
                .build();
    }
}
