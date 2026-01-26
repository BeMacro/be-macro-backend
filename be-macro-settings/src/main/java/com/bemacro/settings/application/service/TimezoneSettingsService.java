package com.bemacro.settings.application.service;

import com.bemacro.settings.application.port.output.TimezoneSettingsRepository;
import com.bemacro.settings.domain.entity.TimezoneSettings;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class TimezoneSettingsService {

    private final TimezoneSettingsRepository repository;

    @Transactional
    public TimezoneSettings getTimezoneSettings() {
        return repository.findFirst()
                .orElseGet(() -> {
                    log.info("No timezone settings found, creating default.");
                    return repository.save(new TimezoneSettings());
                });
    }

    @Transactional
    public TimezoneSettings updateTimezoneSettings(String timezone, Set<DayOfWeek> workingDays, LocalTime start, LocalTime end) {
        TimezoneSettings settings = getTimezoneSettings();

        if (timezone != null) {
            settings.setTimezone(timezone);
        }
        if (workingDays != null) {
            settings.setWorkingDays(workingDays);
        }
        if (start != null) {
            settings.setWorkingHoursStart(start);
        }
        if (end != null) {
            settings.setWorkingHoursEnd(end);
        }

        log.info("Updating timezone settings: timezone={}, workingDays={}, start={}, end={}", timezone, workingDays, start, end);
        return repository.save(settings);
    }
}
