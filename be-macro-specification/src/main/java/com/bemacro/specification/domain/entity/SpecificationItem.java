package com.bemacro.specification.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "specification_items")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationItem {

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "uuid2")
    @Column(columnDefinition = "VARCHAR(36)")
    private UUID id;

    @Column(name = "analysis_id", nullable = false)
    private UUID analysisId;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(name = "item_key", nullable = false)
    private String key;

    @Column(name = "title", length = 1000)
    private String title;

    @Column(name = "item_type", nullable = false)
    private String type;

    @Column(name = "state", nullable = false)
    private String state;

    @Column(name = "mapped_phase")
    private String phase; // BACKLOG, IN_PROGRESS, DONE

    @Column(name = "assignee")
    private String assignee;

    @Column(name = "story_points")
    private Double storyPoints;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "cycle_time_days")
    private Double cycleTimeDays;

    @Column(name = "lead_time_days")
    private Double leadTimeDays;

    @Column(name = "is_defect")
    private boolean isDefect;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id", insertable = false, updatable = false)
    private SpecificationAnalysis analysis;
}
