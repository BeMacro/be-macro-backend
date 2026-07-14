package com.bemacro.specification.domain.entity;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpecificationItem {

    private UUID id;

    private UUID analysisId;

    private String projectKey;

    private String externalId;

    private String key;

    private String title;

    private String type;

    private String state;

    private String phase;

    private String assignee;

    private Double storyPoints;

    private Instant createdAt;

    private Instant updatedAt;

    private Instant resolvedAt;

    private Double cycleTimeDays;

    private Double leadTimeDays;

    private boolean isDefect;

    private Double timeInBacklogDays;

    private Double timeInProgressDays;

    private Instant firstInProgressAt;

    private Integer regressionCount;

    private String webUrl;

    private String priority;

    private String sprintId;

    private String sprintName;

    private String reporter;

    private String labels;

    private String timeInSubPhasesJson;

    private Double reactionTimeDays;
}
