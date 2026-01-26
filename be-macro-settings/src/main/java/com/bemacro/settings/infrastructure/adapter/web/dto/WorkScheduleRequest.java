package com.bemacro.settings.infrastructure.adapter.web.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkScheduleRequest {
    @NotNull
    private String timezone;

    @NotNull
    private Set<DayOfWeek> workDays;

    @NotNull
    private LocalTime shiftStart;

    @NotNull
    private LocalTime shiftEnd;

    @NotNull
    private DayOfWeek weekStartDay;

    private boolean allowOverride;
}
