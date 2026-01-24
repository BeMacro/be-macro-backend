package com.bemacro.specification.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entity representing a phase configuration (e.g., Coding, Review, Test).
 * Phases are ordered and the order determines regression detection.
 * Each phase has active statuses (work in progress) and wait statuses (blocked/waiting).
 */
@Entity
@Table(name = "phase_config")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhaseConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * User-defined name for this phase (e.g., "Coding", "Review", "Testing").
     */
    @Column(nullable = false)
    private String name;

    /**
     * Active statuses - when work is actively being done in this phase.
     * Used for Flow Efficiency calculation.
     */
    @ElementCollection
    @CollectionTable(name = "phase_config_active_statuses", joinColumns = @JoinColumn(name = "phase_config_id"))
    @Column(name = "status")
    @Builder.Default
    private List<String> activeStatuses = new ArrayList<>();

    /**
     * Wait statuses - when work is blocked or waiting in this phase.
     * Used for Flow Efficiency calculation.
     */
    @ElementCollection
    @CollectionTable(name = "phase_config_wait_statuses", joinColumns = @JoinColumn(name = "phase_config_id"))
    @Column(name = "status")
    @Builder.Default
    private List<String> waitStatuses = new ArrayList<>();

    /**
     * Optional color for charts and visualizations.
     */
    @Column(name = "color")
    private String color;

    /**
     * Helper method to get all statuses (both active and wait).
     */
    public List<String> getAllStatuses() {
        List<String> all = new ArrayList<>(activeStatuses);
        all.addAll(waitStatuses);
        return all;
    }
}
