package com.bemacro.messaging.event.activity;

import com.bemacro.messaging.enums.ActivityType;
import java.time.Instant;
import java.util.UUID;

/**
 * Event fired when an external datasource activity occurs.
 * Represents an attempt to perform an external operation.
 */
public record DatasourceActivityEvent(
        UUID datasourceId,
        ActivityType type,
        String endpoint,
        String status,
        String message,
        Long durationMs,
        String actor,
        Instant occurredAt) {
}
