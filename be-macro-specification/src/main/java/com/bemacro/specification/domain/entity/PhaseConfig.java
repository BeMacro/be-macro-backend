package com.bemacro.specification.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entity representing a phase configuration (e.g., Coding, Review, Test).
 * Phases are ordered and the order determines regression detection.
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

    @Column(nullable = false)
    private String name;

    @ElementCollection
    @CollectionTable(name = "phase_config_columns", joinColumns = @JoinColumn(name = "phase_config_id"))
    @Column(name = "column_name")
    @Builder.Default
    private List<String> columns = new ArrayList<>();
}
