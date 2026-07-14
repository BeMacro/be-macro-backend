package com.bemacro.settings.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "work_schedule_config")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkScheduleConfigJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "context_name", nullable = false, unique = true)
    private String contextName;

    @Column(name = "timezone", nullable = false)
    private String timezone;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "work_schedule_days", joinColumns = @JoinColumn(name = "schedule_id"))
    @Column(name = "day_of_week")
    @Enumerated(EnumType.STRING)
    private Set<DayOfWeek> workDays;

    @Column(name = "shift_start", nullable = false)
    private LocalTime shiftStart;

    @Column(name = "shift_end", nullable = false)
    private LocalTime shiftEnd;

    @Column(name = "week_start_day", nullable = false)
    @Enumerated(EnumType.STRING)
    private DayOfWeek weekStartDay;

    @Column(name = "allow_override", nullable = false)
    private boolean allowOverride;
}
