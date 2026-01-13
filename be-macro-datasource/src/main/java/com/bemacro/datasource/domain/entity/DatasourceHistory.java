package com.bemacro.datasource.domain.entity;

import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Builder;
import lombok.AllArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Entity representing a single activity log entry for a datasource.
 * This covers both endpoint activities (sync, fetch) and connection tests.
 */
@Entity
@Table(name = "datasource_history", indexes = {
        @Index(name = "idx_history_datasource_id", columnList = "datasource_id"),
        @Index(name = "idx_history_occurred_at", columnList = "occurred_at"),
        @Index(name = "idx_history_event_type", columnList = "event_type"),
        @Index(name = "idx_history_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DatasourceHistory extends BaseEntity {

    @Column(name = "datasource_id", nullable = false)
    private UUID datasourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 50)
    private HistoryEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private HistoryStatus status;

    @Column(name = "message", length = 500)
    private String message;

    @Column(name = "endpoint", length = 255)
    private String endpoint;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "trigger_user", length = 100)
    private String triggerUser;

    @Column(name = "error_details", columnDefinition = "TEXT")
    private String errorDetails;
}
