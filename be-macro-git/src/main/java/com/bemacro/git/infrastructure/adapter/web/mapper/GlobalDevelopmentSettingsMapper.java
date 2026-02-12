package com.bemacro.git.infrastructure.adapter.web.mapper;

import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.git.domain.entity.settings.WorkScheduleSettings;
import com.bemacro.settings.model.dto.GlobalDevelopmentSettingsDto;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalTime;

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
                .timezone(getWorkScheduleTimezone(entity))
                .workDays(getWorkScheduleWorkDays(entity))
                .workStartTime(getWorkScheduleStartTime(entity))
                .workEndTime(getWorkScheduleEndTime(entity))
                .weekStartDay(getWorkScheduleWeekStartDay(entity))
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

    private static String getWorkScheduleTimezone(GlobalDevelopmentAnalysisSettings entity) {
        WorkScheduleSettings w = entity.getWorkScheduleSettings();
        return w != null ? w.getTimezone() : "UTC";
    }

    private static String getWorkScheduleWorkDays(GlobalDevelopmentAnalysisSettings entity) {
        WorkScheduleSettings w = entity.getWorkScheduleSettings();
        return w != null ? w.getWorkDays() : "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY";
    }

    private static LocalTime getWorkScheduleStartTime(GlobalDevelopmentAnalysisSettings entity) {
        WorkScheduleSettings w = entity.getWorkScheduleSettings();
        return w != null ? w.getWorkStartTime() : LocalTime.of(9, 0);
    }

    private static LocalTime getWorkScheduleEndTime(GlobalDevelopmentAnalysisSettings entity) {
        WorkScheduleSettings w = entity.getWorkScheduleSettings();
        return w != null ? w.getWorkEndTime() : LocalTime.of(18, 0);
    }

    private static DayOfWeek getWorkScheduleWeekStartDay(GlobalDevelopmentAnalysisSettings entity) {
        WorkScheduleSettings w = entity.getWorkScheduleSettings();
        return w != null ? w.getWeekStartDay() : DayOfWeek.MONDAY;
    }
}
