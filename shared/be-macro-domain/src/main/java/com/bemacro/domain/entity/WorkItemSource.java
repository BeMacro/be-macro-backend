package com.bemacro.domain.entity;

import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * The Source of Truth for Work Item data.
 * <p>
 * This entity stores the raw data fetched from external systems (Jira, Azure).
 * It acts as an immutable history record (Black Box).
 * Metric calculations are derived from this entity, never modifying it.
 * </p>
 * See: metric_collector_design.md Section 5.A
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkItemSource extends BaseEntity {

    private UUID datasourceId;

    private String externalId;

    private String externalKey;

    private String jsonPayload;

    private Instant sourceUpdatedAt;

    private Instant fetchedAt;

    @Builder.Default
    private boolean isDirty = true;
}
