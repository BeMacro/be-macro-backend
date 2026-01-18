package com.bemacro.specification.domain.entity;

import com.bemacro.specification.model.enums.AgileMethodology;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Root entity for Specification Analysis configuration.
 * Represents the complete analysis setup for a single board/datasource.
 */
@Entity
@Table(name = "specification_analysis")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AgileMethodology methodology;

    /**
     * Reaction time phases (ordered).
     * The order in which phases are defined matters for regression detection.
     */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "analysis_id_reaction")
    @OrderColumn(name = "phase_order")
    @Builder.Default
    private List<PhaseConfig> reactionTimePhases = new ArrayList<>();

    /**
     * Cycle time phases (ordered).
     * The order in which phases are defined matters for regression detection.
     */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "analysis_id_cycle")
    @OrderColumn(name = "phase_order")
    @Builder.Default
    private List<PhaseConfig> cycleTimePhases = new ArrayList<>();

    /**
     * Statuses that represent "Done" state.
     */
    @ElementCollection
    @CollectionTable(name = "analysis_done_statuses", joinColumns = @JoinColumn(name = "analysis_id"))
    @Column(name = "status")
    @Builder.Default
    private List<String> doneStatuses = new ArrayList<>();

    @Embedded
    @Builder.Default
    private DefectConfig defectConfig = new DefectConfig();

    @Embedded
    @Builder.Default
    private PolicyConfig policyConfig = new PolicyConfig();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
