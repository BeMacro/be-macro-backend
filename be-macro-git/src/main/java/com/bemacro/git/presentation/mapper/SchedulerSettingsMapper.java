package com.bemacro.git.presentation.mapper;

import com.bemacro.git.domain.entity.settings.SchedulerSettings;
import com.bemacro.scheduler.application.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.application.dto.UpdateSchedulerSettingsRequest;
import org.springframework.stereotype.Component;

/**
 * Maps between SchedulerSettings entity and scheduler module DTOs.
 * Same structure for any scope (development, specification); only the API path differs.
 */
@Component
public class SchedulerSettingsMapper {

    public SchedulerSettingsDto toDto(SchedulerSettings entity) {
        if (entity == null) {
            return null;
        }
        return SchedulerSettingsDto.builder()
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

    /**
     * Applies request fields to entity (PATCH-style; only non-null fields).
     */
    public void applyToEntity(UpdateSchedulerSettingsRequest request, SchedulerSettings entity) {
        if (request == null || entity == null) {
            return;
        }
        if (request.getSchedulerEnabled() != null) entity.setSchedulerEnabled(request.getSchedulerEnabled());
        if (request.getFetchIntervalMinutes() != null) entity.setFetchIntervalMinutes(request.getFetchIntervalMinutes());
        if (request.getReanalysisIntervalHours() != null) entity.setReanalysisIntervalHours(request.getReanalysisIntervalHours());
        if (request.getInitialSyncDays() != null) entity.setInitialSyncDays(request.getInitialSyncDays());
        if (request.getInactiveThresholdDays() != null) entity.setInactiveThresholdDays(request.getInactiveThresholdDays());
        if (request.getMaxRetries() != null) entity.setMaxRetries(request.getMaxRetries());
        if (request.getRetryDelayMs() != null) entity.setRetryDelayMs(request.getRetryDelayMs());
        if (request.getRunIntervalMinutes() != null) entity.setRunIntervalMinutes(request.getRunIntervalMinutes());
    }
}
