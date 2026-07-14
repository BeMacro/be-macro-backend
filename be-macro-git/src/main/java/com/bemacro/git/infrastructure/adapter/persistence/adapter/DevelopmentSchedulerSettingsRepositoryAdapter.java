package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.git.application.port.output.GlobalDevelopmentAnalysisSettingsRepository;
import com.bemacro.git.domain.entity.GlobalDevelopmentAnalysisSettings;
import com.bemacro.git.domain.entity.settings.SchedulerSettings;
import com.bemacro.git.presentation.mapper.SchedulerSettingsMapper;
import com.bemacro.scheduler.application.dto.SchedulerSettingsDto;
import com.bemacro.scheduler.application.dto.UpdateSchedulerSettingsRequest;
import com.bemacro.scheduler.application.port.output.SchedulerSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Development scope implementation of {@link SchedulerSettingsRepository}.
 * Persists global scheduler settings via {@link GlobalDevelopmentAnalysisSettings} and scheduler_settings table.
 *
 * @author Omer Karabas
 */
@Component
@Primary
@Qualifier("development")
@RequiredArgsConstructor
public class DevelopmentSchedulerSettingsRepositoryAdapter implements SchedulerSettingsRepository {

    private final GlobalDevelopmentAnalysisSettingsRepository repository;
    private final SchedulerSettingsMapper schedulerSettingsMapper;

    @Override
    @Transactional
    public Optional<SchedulerSettingsDto> find() {
        return repository.find()
                .map(global -> {
                    SchedulerSettings s = global.getSchedulerSettings();
                    if (s == null) {
                        global.setSchedulerSettings(new SchedulerSettings());
                        repository.save(global);
                        s = global.getSchedulerSettings();
                    }
                    return Optional.of(schedulerSettingsMapper.toDto(s));
                })
                .orElse(Optional.empty());
    }

    @Override
    @Transactional
    public SchedulerSettingsDto save(UpdateSchedulerSettingsRequest request) {
        GlobalDevelopmentAnalysisSettings global = Assert.requirePresent(
                repository.find(), ErrorCode.NOT_FOUND, "error.globalSettingsNotFound");
        if (global.getSchedulerSettings() == null) {
            global.setSchedulerSettings(new SchedulerSettings());
        }
        schedulerSettingsMapper.applyToEntity(request, global.getSchedulerSettings());
        repository.save(global);
        return schedulerSettingsMapper.toDto(global.getSchedulerSettings());
    }
}
