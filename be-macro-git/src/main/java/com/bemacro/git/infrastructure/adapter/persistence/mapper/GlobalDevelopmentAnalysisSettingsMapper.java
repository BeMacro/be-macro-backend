package com.bemacro.git.infrastructure.adapter.persistence.mapper;

import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.git.domain.entity.settings.EfficiencySettings;
import com.bemacro.git.domain.entity.settings.ExclusionSettings;
import com.bemacro.git.domain.entity.settings.PrSettings;
import com.bemacro.git.domain.entity.settings.SchedulerSettings;
import com.bemacro.git.domain.entity.settings.WorkScheduleSettings;
import com.bemacro.git.infrastructure.adapter.persistence.entity.EfficiencySettingsJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.ExcludedCommitJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.ExclusionSettingsJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.GlobalDevelopmentAnalysisSettingsJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.PrSettingsJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.SchedulerSettingsJpaEntity;
import com.bemacro.git.infrastructure.adapter.persistence.entity.WorkScheduleSettingsJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface GlobalDevelopmentAnalysisSettingsMapper {

    @Mapping(target = "efficiencySettings", expression = "java(toJpaEfficiencySettings(domain.getEfficiencySettings()))")
    @Mapping(target = "prSettings", expression = "java(toJpaPrSettings(domain.getPrSettings()))")
    @Mapping(target = "exclusionSettings", expression = "java(toJpaExclusionSettings(domain.getExclusionSettings()))")
    @Mapping(target = "schedulerSettings", expression = "java(toJpaSchedulerSettings(domain.getSchedulerSettings()))")
    @Mapping(target = "workScheduleSettings", expression = "java(toJpaWorkScheduleSettings(domain.getWorkScheduleSettings()))")
    GlobalDevelopmentAnalysisSettingsJpaEntity toJpaEntity(GlobalDevelopmentAnalysisSettings domain);

    @Mapping(target = "efficiencySettings", expression = "java(toDomainEfficiencySettings(jpaEntity.getEfficiencySettings()))")
    @Mapping(target = "prSettings", expression = "java(toDomainPrSettings(jpaEntity.getPrSettings()))")
    @Mapping(target = "exclusionSettings", expression = "java(toDomainExclusionSettings(jpaEntity.getExclusionSettings()))")
    @Mapping(target = "schedulerSettings", expression = "java(toDomainSchedulerSettings(jpaEntity.getSchedulerSettings()))")
    @Mapping(target = "workScheduleSettings", expression = "java(toDomainWorkScheduleSettings(jpaEntity.getWorkScheduleSettings()))")
    GlobalDevelopmentAnalysisSettings toDomain(GlobalDevelopmentAnalysisSettingsJpaEntity jpaEntity);

    default EfficiencySettingsJpaEntity toJpaEfficiencySettings(EfficiencySettings domain) {
        if (domain == null) return null;
        return EfficiencySettingsJpaEntity.builder()
                .id(domain.getId())
                .churnThresholdDays(domain.getChurnThresholdDays())
                .newWorkMultiplier(domain.getNewWorkMultiplier())
                .refactorMultiplier(domain.getRefactorMultiplier())
                .churnMultiplier(domain.getChurnMultiplier())
                .helpOthersMultiplier(domain.getHelpOthersMultiplier())
                .additionMultiplier(domain.getAdditionMultiplier())
                .deletionMultiplier(domain.getDeletionMultiplier())
                .build();
    }

    default EfficiencySettings toDomainEfficiencySettings(EfficiencySettingsJpaEntity entity) {
        if (entity == null) return null;
        return EfficiencySettings.builder()
                .id(entity.getId())
                .churnThresholdDays(entity.getChurnThresholdDays())
                .newWorkMultiplier(entity.getNewWorkMultiplier())
                .refactorMultiplier(entity.getRefactorMultiplier())
                .churnMultiplier(entity.getChurnMultiplier())
                .helpOthersMultiplier(entity.getHelpOthersMultiplier())
                .additionMultiplier(entity.getAdditionMultiplier())
                .deletionMultiplier(entity.getDeletionMultiplier())
                .build();
    }

    default PrSettingsJpaEntity toJpaPrSettings(PrSettings domain) {
        if (domain == null) return null;
        return PrSettingsJpaEntity.builder()
                .id(domain.getId())
                .smallPrLines(domain.getSmallPrLines())
                .mediumPrMaxLines(domain.getMediumPrMaxLines())
                .largePrLines(domain.getLargePrLines())
                .firstReviewTargetHours(domain.getFirstReviewTargetHours())
                .mergeTimeTargetHours(domain.getMergeTimeTargetHours())
                .includeDraftPrs(domain.getIncludeDraftPrs())
                .includeClosedPrs(domain.getIncludeClosedPrs())
                .build();
    }

    default PrSettings toDomainPrSettings(PrSettingsJpaEntity entity) {
        if (entity == null) return null;
        return PrSettings.builder()
                .id(entity.getId())
                .smallPrLines(entity.getSmallPrLines())
                .mediumPrMaxLines(entity.getMediumPrMaxLines())
                .largePrLines(entity.getLargePrLines())
                .firstReviewTargetHours(entity.getFirstReviewTargetHours())
                .mergeTimeTargetHours(entity.getMergeTimeTargetHours())
                .includeDraftPrs(entity.getIncludeDraftPrs())
                .includeClosedPrs(entity.getIncludeClosedPrs())
                .build();
    }

    default ExclusionSettingsJpaEntity toJpaExclusionSettings(ExclusionSettings domain) {
        if (domain == null) return null;
        return ExclusionSettingsJpaEntity.builder()
                .id(domain.getId())
                .excludedExtensions(domain.getExcludedExtensions())
                .excludedPaths(domain.getExcludedPaths())
                .maxFileSizeKb(domain.getMaxFileSizeKb())
                .maxLinesPerFile(domain.getMaxLinesPerFile())
                .excludeMergeCommits(domain.getExcludeMergeCommits())
                .excludeBotCommits(domain.getExcludeBotCommits())
                .botPatterns(domain.getBotPatterns())
                .build();
    }

    default ExclusionSettings toDomainExclusionSettings(ExclusionSettingsJpaEntity entity) {
        if (entity == null) return null;
        return ExclusionSettings.builder()
                .id(entity.getId())
                .excludedExtensions(entity.getExcludedExtensions())
                .excludedPaths(entity.getExcludedPaths())
                .maxFileSizeKb(entity.getMaxFileSizeKb())
                .maxLinesPerFile(entity.getMaxLinesPerFile())
                .excludeMergeCommits(entity.getExcludeMergeCommits())
                .excludeBotCommits(entity.getExcludeBotCommits())
                .botPatterns(entity.getBotPatterns())
                .build();
    }

    default SchedulerSettingsJpaEntity toJpaSchedulerSettings(SchedulerSettings domain) {
        if (domain == null) return null;
        return SchedulerSettingsJpaEntity.builder()
                .id(domain.getId())
                .schedulerEnabled(domain.getSchedulerEnabled())
                .fetchIntervalMinutes(domain.getFetchIntervalMinutes())
                .reanalysisIntervalHours(domain.getReanalysisIntervalHours())
                .initialSyncDays(domain.getInitialSyncDays())
                .inactiveThresholdDays(domain.getInactiveThresholdDays())
                .maxRetries(domain.getMaxRetries())
                .retryDelayMs(domain.getRetryDelayMs())
                .runIntervalMinutes(domain.getRunIntervalMinutes())
                .build();
    }

    default SchedulerSettings toDomainSchedulerSettings(SchedulerSettingsJpaEntity entity) {
        if (entity == null) return null;
        return SchedulerSettings.builder()
                .id(entity.getId())
                .schedulerEnabled(entity.getSchedulerEnabled())
                .fetchIntervalMinutes(entity.getFetchIntervalMinutes())
                .reanalysisIntervalHours(entity.getReanalysisIntervalHours())
                .initialSyncDays(entity.getInitialSyncDays())
                .inactiveThresholdDays(entity.getInactiveThresholdDays())
                .maxRetries(entity.getMaxRetries())
                .retryDelayMs(entity.getRetryDelayMs())
                .runIntervalMinutes(entity.getRunIntervalMinutes())
                .build();
    }

    default WorkScheduleSettingsJpaEntity toJpaWorkScheduleSettings(WorkScheduleSettings domain) {
        if (domain == null) return null;
        return WorkScheduleSettingsJpaEntity.builder()
                .id(domain.getId())
                .timezone(domain.getTimezone())
                .workDays(domain.getWorkDays())
                .workStartTime(domain.getWorkStartTime())
                .workEndTime(domain.getWorkEndTime())
                .weekStartDay(domain.getWeekStartDay())
                .build();
    }

    default WorkScheduleSettings toDomainWorkScheduleSettings(WorkScheduleSettingsJpaEntity entity) {
        if (entity == null) return null;
        return WorkScheduleSettings.builder()
                .id(entity.getId())
                .timezone(entity.getTimezone())
                .workDays(entity.getWorkDays())
                .workStartTime(entity.getWorkStartTime())
                .workEndTime(entity.getWorkEndTime())
                .weekStartDay(entity.getWeekStartDay())
                .build();
    }
}
