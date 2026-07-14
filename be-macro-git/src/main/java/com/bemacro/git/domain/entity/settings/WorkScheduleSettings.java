package com.bemacro.git.domain.entity.settings;

import lombok.*;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkScheduleSettings {

    private UUID id;

    @Builder.Default
    private String timezone = "UTC";

    @Builder.Default
    private String workDays = "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY";

    @Builder.Default
    private LocalTime workStartTime = LocalTime.of(9, 0);

    @Builder.Default
    private LocalTime workEndTime = LocalTime.of(18, 0);

    @Builder.Default
    private DayOfWeek weekStartDay = DayOfWeek.MONDAY;
}
