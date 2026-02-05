package com.bemacro.domain.entity;

import jakarta.persistence.*;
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
@Entity
@Table(name = "work_item_source", uniqueConstraints = {
        @UniqueConstraint(name = "uk_work_item_source_datasource_external", columnNames = {"datasource_id", "external_id"})
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkItemSource extends BaseEntity {

    /**
     * The Datasource this item belongs to.
     */
    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    /**
     * The immutable ID from the external system (e.g., Jira "10023").
     * This is the primary key for sync logic.
     */
    @Column(name = "external_id", nullable = false)
    private String externalId;

    /**
     * The human-readable key (e.g., "PROJ-123").
     * Can change (e.g., move project), so it's not the sync key.
     */
    @Column(name = "external_key", nullable = false)
    private String externalKey;

    /**
     * The raw JSON payload from the external system.
     * Must include "changelog" or "history" data.
     */
    @Lob
    @Column(name = "json_payload", nullable = false, columnDefinition = "TEXT")
    private String jsonPayload;

    /**
     * The 'updated' timestamp from the source system.
     * Used for incremental sync (fetch only if source > last_sync).
     */
    @Column(name = "source_updated_at", nullable = false)
    private Instant sourceUpdatedAt;

    /**
     * When we last fetched/updated this record.
     */
    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    /**
     * Dirty flag to trigger re-calculation of derived metrics.
     * True when payload is updated.
     */
    @Column(name = "is_dirty", nullable = false)
    @Builder.Default
    private boolean isDirty = true;
}
