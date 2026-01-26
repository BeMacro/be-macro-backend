package com.bemacro.settings.domain.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "work_schedule_config")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkScheduleConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "context_name", nullable = false, unique = true)
    private String contextName; // e.g., "global", "development"

    @Column(name = "timezone", nullable = false)
    private String timezone;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "work_schedule_days", joinColumns = @JoinColumn(name = "schedule_id"))
    @Column(name = "day_of_week")
    @Enumerated(EnumType.STRING)
    private Set<java.time.DayOfWeek> workDays;

    @Column(name = "shift_start", nullable = false)
    private LocalTime shiftStart;

    @Column(name = "shift_end", nullable = false)
    private LocalTime shiftEnd;

    @Column(name = "week_start_day", nullable = false)
    @Enumerated(EnumType.STRING)
    private java.time.DayOfWeek weekStartDay;

    @Column(name = "allow_override", nullable = false)
    private boolean allowOverride;
}
