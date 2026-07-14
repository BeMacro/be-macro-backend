package com.bemacro.specification.infrastructure.adapter.persistence.entity;

import com.bemacro.specification.model.enums.PhaseType;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "phase_config")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PhaseConfigJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "phase_type", nullable = false)
    private PhaseType phaseType;

    @Column(nullable = false)
    private String name;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @ElementCollection
    @CollectionTable(name = "phase_config_active_statuses", joinColumns = @JoinColumn(name = "phase_config_id"))
    @Column(name = "status")
    @Builder.Default
    private List<String> activeStatuses = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "phase_config_wait_statuses", joinColumns = @JoinColumn(name = "phase_config_id"))
    @Column(name = "status")
    @Builder.Default
    private List<String> waitStatuses = new ArrayList<>();

    @Column(name = "color")
    private String color;
}
