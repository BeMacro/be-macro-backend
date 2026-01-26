package com.bemacro.settings.infrastructure.adapter.web.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

@Data
@NoArgsConstructor
public class UpdateTimezoneSettingsRequest {

    @NotNull(message = "Timezone cannot be null")
    private String timezone;

    @NotNull(message = "Working days cannot be null")
    private Set<DayOfWeek> workingDays;

    @NotNull(message = "Working hours start cannot be null")
    private LocalTime workingHoursStart;

    @NotNull(message = "Working hours end cannot be null")
    private LocalTime workingHoursEnd;
}
