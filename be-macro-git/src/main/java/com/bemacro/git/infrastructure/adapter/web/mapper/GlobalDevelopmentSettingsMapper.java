package com.bemacro.git.infrastructure.adapter.web.mapper;

import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.settings.model.dto.GlobalDevelopmentSettingsDto;
import org.springframework.stereotype.Component;

/**
 * Mapper for GlobalDevelopmentAnalysisSettings.
 */
@Component
public class GlobalDevelopmentSettingsMapper {

    public GlobalDevelopmentSettingsDto toDto(GlobalDevelopmentAnalysisSettings entity) {
        if (entity == null) {
            return null;
        }
        return GlobalDevelopmentSettingsDto.builder()
                .id(entity.getId())
                .churnThresholdDays(entity.getEfficiencySettings().getChurnThresholdDays())
                .newWorkMultiplier(entity.getEfficiencySettings().getNewWorkMultiplier())
                .refactorMultiplier(entity.getEfficiencySettings().getRefactorMultiplier())
                .churnMultiplier(entity.getEfficiencySettings().getChurnMultiplier())
                .helpOthersMultiplier(entity.getEfficiencySettings().getHelpOthersMultiplier())
                .additionMultiplier(entity.getEfficiencySettings().getAdditionMultiplier())
                .deletionMultiplier(entity.getEfficiencySettings().getDeletionMultiplier())
                .smallPrLines(entity.getPrSettings().getSmallPrLines())
                .mediumPrMaxLines(entity.getPrSettings().getMediumPrMaxLines())
                .largePrLines(entity.getPrSettings().getLargePrLines())
                .firstReviewTargetHours(entity.getPrSettings().getFirstReviewTargetHours())
                .mergeTimeTargetHours(entity.getPrSettings().getMergeTimeTargetHours())
                .includeDraftPrsDefault(entity.getPrSettings().getIncludeDraftPrs())
                .includeClosedPrsDefault(entity.getPrSettings().getIncludeClosedPrs())
                .excludedExtensionsDefault(entity.getExclusionSettings().getExcludedExtensions())
                .excludedPathsDefault(entity.getExclusionSettings().getExcludedPaths())
                .maxFileSizeKbDefault(entity.getExclusionSettings().getMaxFileSizeKb())
                .maxLinesPerFileDefault(entity.getExclusionSettings().getMaxLinesPerFile())
                .excludeMergeCommitsDefault(entity.getExclusionSettings().getExcludeMergeCommits())
                .excludeBotCommitsDefault(entity.getExclusionSettings().getExcludeBotCommits())
                .botPatternsDefault(entity.getExclusionSettings().getBotPatterns())
                .schedulerEnabledDefault(entity.getSchedulerSettings().getSchedulerEnabled())
                .fetchIntervalMinutes(entity.getSchedulerSettings().getFetchIntervalMinutes())
                .reanalysisIntervalHours(entity.getSchedulerSettings().getReanalysisIntervalHours())
                .initialSyncDays(entity.getSchedulerSettings().getInitialSyncDays())
                .inactiveThresholdDays(entity.getSchedulerSettings().getInactiveThresholdDays())
                .maxRetries(entity.getSchedulerSettings().getMaxRetries())
                .retryDelayMs(entity.getSchedulerSettings().getRetryDelayMs())
                .timezone(entity.getWorkScheduleSettings().getTimezone())
                .workDays(entity.getWorkScheduleSettings().getWorkDays())
                .workStartTime(entity.getWorkScheduleSettings().getWorkStartTime())
                .workEndTime(entity.getWorkScheduleSettings().getWorkEndTime())
                .weekStartDay(entity.getWorkScheduleSettings().getWeekStartDay())
                .maxCommitsPerRun(entity.getMaxCommitsPerRun())
                .batchSize(entity.getBatchSize())
                .churnThresholdOverrideAllowed(entity.isChurnThresholdOverrideAllowed())
                .workTypeMultipliersOverrideAllowed(entity.isWorkTypeMultipliersOverrideAllowed())
                .fileOperationsOverrideAllowed(entity.isFileOperationsOverrideAllowed())
                .fileExclusionsOverrideAllowed(entity.isFileExclusionsOverrideAllowed())
                .commitExclusionsOverrideAllowed(entity.isCommitExclusionsOverrideAllowed())
                .prSizeOverrideAllowed(entity.isPrSizeOverrideAllowed())
                .prTimeTargetsOverrideAllowed(entity.isPrTimeTargetsOverrideAllowed())
                .prFiltersOverrideAllowed(entity.isPrFiltersOverrideAllowed())
                .schedulerOverrideAllowed(entity.isSchedulerOverrideAllowed())
                .bottleneckRulesOverrideAllowed(entity.isBottleneckRulesOverrideAllowed())
                .workScheduleOverrideAllowed(entity.isWorkScheduleOverrideAllowed())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .updatedBy(entity.getUpdatedBy())
                .build();
    }
}
