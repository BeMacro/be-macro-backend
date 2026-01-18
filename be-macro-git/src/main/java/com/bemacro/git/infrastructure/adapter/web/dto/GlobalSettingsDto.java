package com.bemacro.git.infrastructure.adapter.web.dto;

import com.bemacro.git.domain.entity.GlobalAnalysisSettings;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO for GlobalAnalysisSettings.
 *
 * @author Omer Karabas
 */
@Builder
public record GlobalSettingsDto(
        UUID id,

        // Thresholds
        int legacyThresholdDays,
        int churnThresholdDays,
        int largePrLines,
        int reviewTimeTargetHours,

        // Multipliers
        double churnMultiplier,
        double newWorkMultiplier,
        double refactorMultiplier,
        double additionMultiplier,
        double deletionMultiplier,

        // Scheduler
        int fetchIntervalMinutes,
        int reanalysisIntervalHours,
        int initialSyncDays,
        int maxRetries,
        long retryDelayMs,
        boolean schedulerEnabledDefault,

        // Analysis
        int maxCommitsPerRun,
        int batchSize,
        int maxFileSizeMb,

        // Metadata
        Instant createdAt,
        Instant updatedAt,
        String updatedBy) {
    public static GlobalSettingsDto from(GlobalAnalysisSettings entity) {
        return GlobalSettingsDto.builder()
                .id(entity.getId())
                .legacyThresholdDays(entity.getLegacyThresholdDays())
                .churnThresholdDays(entity.getChurnThresholdDays())
                .largePrLines(entity.getLargePrLines())
                .reviewTimeTargetHours(entity.getReviewTimeTargetHours())
                .churnMultiplier(entity.getChurnMultiplier())
                .newWorkMultiplier(entity.getNewWorkMultiplier())
                .refactorMultiplier(entity.getRefactorMultiplier())
                .additionMultiplier(entity.getAdditionMultiplier())
                .deletionMultiplier(entity.getDeletionMultiplier())
                .fetchIntervalMinutes(entity.getFetchIntervalMinutes())
                .reanalysisIntervalHours(entity.getReanalysisIntervalHours())
                .initialSyncDays(entity.getInitialSyncDays())
                .maxRetries(entity.getMaxRetries())
                .retryDelayMs(entity.getRetryDelayMs())
                .schedulerEnabledDefault(entity.isSchedulerEnabledDefault())
                .maxCommitsPerRun(entity.getMaxCommitsPerRun())
                .batchSize(entity.getBatchSize())
                .maxFileSizeMb(entity.getMaxFileSizeMb())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .updatedBy(entity.getUpdatedBy())
                .build();
    }
}
