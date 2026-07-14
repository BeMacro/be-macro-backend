package com.bemacro.datasource.domain.entity;

import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Entity representing a single activity log entry for a datasource.
 * This covers both endpoint activities (sync, fetch) and connection tests.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DatasourceHistory {

    private UUID id;
    private Instant createdAt;
    private Instant lastModifiedAt;
    private Long version;

    private UUID datasourceId;

    private HistoryEventType eventType;

    private HistoryStatus status;

    private String message;

    private String endpoint;

    private Long durationMs;

    private Instant occurredAt;

    private String triggerUser;

    private String errorDetails;
}