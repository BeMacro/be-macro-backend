package com.bemacro.settings.infrastructure.adapter.web.dto;

import com.bemacro.settings.domain.entity.TimezoneSettings;
import lombok.Builder;
import lombok.Data;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
public class TimezoneSettingsDto {
    private UUID id;
    private String timezone;
    private Set<DayOfWeek> workingDays;
    private LocalTime workingHoursStart;
    private LocalTime workingHoursEnd;
    private Instant createdAt;
    private Instant updatedAt;

    public static TimezoneSettingsDto from(TimezoneSettings entity) {
        return TimezoneSettingsDto.builder()
                .id(entity.getId())
                .timezone(entity.getTimezone())
                .workingDays(entity.getWorkingDays())
                .workingHoursStart(entity.getWorkingHoursStart())
                .workingHoursEnd(entity.getWorkingHoursEnd())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
