package com.bemacro.settings.infrastructure.adapter.web.dto;

import com.bemacro.settings.domain.entity.WorkScheduleConfig;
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
public class WorkScheduleResponse {
    private UUID id;
    private String contextName;
    private String timezone;
    private Set<DayOfWeek> workDays;
    private LocalTime shiftStart;
    private LocalTime shiftEnd;
    private DayOfWeek weekStartDay;
    private boolean allowOverride;

    public static WorkScheduleResponse from(WorkScheduleConfig config) {
        return WorkScheduleResponse.builder()
                .id(config.getId())
                .contextName(config.getContextName())
                .timezone(config.getTimezone())
                .workDays(config.getWorkDays())
                .shiftStart(config.getShiftStart())
                .shiftEnd(config.getShiftEnd())
                .weekStartDay(config.getWeekStartDay())
                .allowOverride(config.isAllowOverride())
                .build();
    }
}
