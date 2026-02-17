package com.bemacro.specification.infrastructure.scheduler;

import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository;
import com.bemacro.scheduler.presentation.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.presentation.request.UpdateSchedulerSettingsRequest;
import com.bemacro.specification.domain.entity.GlobalSpecificationSchedulerSettings;
import com.bemacro.specification.infrastructure.repository.GlobalSpecificationSchedulerSettingsJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Adapter implementing SchedulerSettingsRepository for Specification module.
 * Registered with scope "global-specification" in SchedulerSettingsRepositoryRegistry.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component("specification")
@RequiredArgsConstructor
public class SpecificationSchedulerSettingsRepository implements SchedulerSettingsRepository {

    private final GlobalSpecificationSchedulerSettingsJpaRepository jpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<SchedulerSettingsDto> find() {
        return jpaRepository.findAll().stream()
                .findFirst()
                .map(this::toDto);
    }

    @Override
    @Transactional
    public SchedulerSettingsDto save(UpdateSchedulerSettingsRequest request) {
        GlobalSpecificationSchedulerSettings settings = jpaRepository.findAll()
                .stream()
                .findFirst()
                .orElseGet(() -> GlobalSpecificationSchedulerSettings.createDefault());

        if (request.getSchedulerEnabled() != null) {
            settings.setSchedulerEnabled(request.getSchedulerEnabled());
        }
        if (request.getFetchIntervalMinutes() != null) {
            settings.setSyncIntervalMinutes(request.getFetchIntervalMinutes());
        }
        if (request.getReanalysisIntervalHours() != null) {
            settings.setReanalysisIntervalHours(request.getReanalysisIntervalHours());
        }
        if (request.getInitialSyncDays() != null) {
            settings.setInitialSyncDays(request.getInitialSyncDays());
        }
        if (request.getInactiveThresholdDays() != null) {
            settings.setInactiveThresholdDays(request.getInactiveThresholdDays());
        }
        if (request.getMaxRetries() != null) {
            settings.setMaxRetries(request.getMaxRetries());
        }
        if (request.getRetryDelayMs() != null) {
            settings.setRetryDelayMs(request.getRetryDelayMs());
        }
        if (request.getRunIntervalMinutes() != null) {
            settings.setRunIntervalMinutes(request.getRunIntervalMinutes());
        }

        GlobalSpecificationSchedulerSettings saved = jpaRepository.save(settings);
        return toDto(saved);
    }

    private SchedulerSettingsDto toDto(GlobalSpecificationSchedulerSettings entity) {
        return SchedulerSettingsDto.builder()
                .schedulerEnabled(entity.getSchedulerEnabled())
                .fetchIntervalMinutes(entity.getSyncIntervalMinutes())
                .reanalysisIntervalHours(entity.getReanalysisIntervalHours())
                .initialSyncDays(entity.getInitialSyncDays())
                .inactiveThresholdDays(entity.getInactiveThresholdDays())
                .maxRetries(entity.getMaxRetries())
                .retryDelayMs(entity.getRetryDelayMs())
                .runIntervalMinutes(entity.getRunIntervalMinutes())
                .build();
    }
}
