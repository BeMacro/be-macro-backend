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

    /**
     * Source project key for this item.
     * Important for multi-project analyses to track item origin.
     */
    @Column(name = "project_key")
    private String projectKey;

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

    @Column(name = "time_in_backlog_days")
    private Double timeInBacklogDays;

    @Column(name = "time_in_progress_days")
    private Double timeInProgressDays;

    @Column(name = "first_in_progress_at")
    private Instant firstInProgressAt;

    @Column(name = "regression_count")
    private Integer regressionCount;

    @Column(name = "web_url", length = 2000)
    private String webUrl;

    @Column(name = "priority", length = 100)
    private String priority;

    @Column(name = "sprint_id")
    private String sprintId;

    @Column(name = "sprint_name")
    private String sprintName;

    @Column(name = "reporter")
    private String reporter;

    @Column(name = "labels", length = 2000)
    private String labels;

    @Column(name = "time_in_sub_phases", columnDefinition = "TEXT")
    private String timeInSubPhasesJson;

    @Column(name = "reaction_time_days")
    private Double reactionTimeDays;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "analysis_id", insertable = false, updatable = false)
    private SpecificationAnalysis analysis;
}
