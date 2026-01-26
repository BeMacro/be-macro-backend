package com.bemacro.settings.application.service;

import com.bemacro.settings.domain.entity.WorkScheduleConfig;
import com.bemacro.settings.infrastructure.persistence.repository.WorkScheduleRepository;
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
public class WorkScheduleService {

    private final WorkScheduleRepository repository;

    @Transactional(readOnly = true)
    public WorkScheduleConfig getWorkSchedule(String contextName) {
        return repository.findByContextName(contextName)
                .orElseGet(() -> getDefaultSchedule(contextName));
    }

    @Transactional
    public WorkScheduleConfig updateWorkSchedule(String contextName, WorkScheduleConfig newConfig) {
        return repository.findByContextName(contextName)
                .map(existing -> {
                    existing.setTimezone(newConfig.getTimezone());
                    existing.setWorkDays(newConfig.getWorkDays());
                    existing.setShiftStart(newConfig.getShiftStart());
                    existing.setShiftEnd(newConfig.getShiftEnd());
                    existing.setWeekStartDay(newConfig.getWeekStartDay());
                    existing.setAllowOverride(newConfig.isAllowOverride());
                    return repository.save(existing);
                })
                .orElseGet(() -> {
                    newConfig.setContextName(contextName);
                    return repository.save(newConfig);
                });
    }

    private WorkScheduleConfig getDefaultSchedule(String contextName) {
        return WorkScheduleConfig.builder()
                .contextName(contextName)
                .timezone("UTC")
                .workDays(Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY))
                .shiftStart(LocalTime.of(9, 0))
                .shiftEnd(LocalTime.of(17, 0))
                .weekStartDay(DayOfWeek.MONDAY)
                .allowOverride(true)
                .build();
    }
}
