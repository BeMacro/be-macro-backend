package com.bemacro.settings.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkScheduleConfig {

    private UUID id;
    private String contextName;
    private String timezone;
    private Set<DayOfWeek> workDays;
    private LocalTime shiftStart;
    private LocalTime shiftEnd;
    private DayOfWeek weekStartDay;
    private boolean allowOverride;
}
