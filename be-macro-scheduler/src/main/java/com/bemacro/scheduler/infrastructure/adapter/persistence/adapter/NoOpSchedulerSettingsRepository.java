package com.bemacro.scheduler.infrastructure.adapter.persistence.adapter;

import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository;
import com.bemacro.scheduler.presentation.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.presentation.request.UpdateSchedulerSettingsRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * No-op implementation when no module provides SchedulerSettingsRepository.
 * find() returns empty; save() does not persist but returns a DTO built from the request for contract satisfaction.
 * Use a real implementation (e.g. in be-macro-git) to persist scheduler settings.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
@ConditionalOnMissingBean(SchedulerSettingsRepository.class)
public class NoOpSchedulerSettingsRepository implements SchedulerSettingsRepository {

    @Override
    public Optional<SchedulerSettingsDto> find() {
        log.trace("NoOpSchedulerSettingsRepository: find() returning empty (no persistence configured)");
        return Optional.empty();
    }

    @Override
    public SchedulerSettingsDto save(UpdateSchedulerSettingsRequest request) {
        log.trace("NoOpSchedulerSettingsRepository: save ignored (no persistence configured)");
        if (request == null) {
            return SchedulerSettingsDto.builder().build();
        }
        return SchedulerSettingsDto.builder()
                .id(UUID.randomUUID())
                .schedulerEnabled(request.getSchedulerEnabled())
                .fetchIntervalMinutes(request.getFetchIntervalMinutes())
                .reanalysisIntervalHours(request.getReanalysisIntervalHours())
                .initialSyncDays(request.getInitialSyncDays())
                .inactiveThresholdDays(request.getInactiveThresholdDays())
                .maxRetries(request.getMaxRetries())
                .retryDelayMs(request.getRetryDelayMs())
                .runIntervalMinutes(request.getRunIntervalMinutes())
                .build();
    }
}
