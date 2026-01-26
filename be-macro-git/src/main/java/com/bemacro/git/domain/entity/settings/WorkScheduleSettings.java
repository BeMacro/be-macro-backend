package com.bemacro.git.domain.entity.settings;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "work_schedule_settings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkScheduleSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "timezone", nullable = false)
    @Builder.Default
    private String timezone = "UTC";

    @Column(name = "work_days", nullable = false)
    @Builder.Default
    private String workDays = "MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY";

    @Column(name = "work_start_hour", nullable = false)
    @Builder.Default
    private Integer workStartHour = 9;

    @Column(name = "work_end_hour", nullable = false)
    @Builder.Default
    private Integer workEndHour = 18;
}
