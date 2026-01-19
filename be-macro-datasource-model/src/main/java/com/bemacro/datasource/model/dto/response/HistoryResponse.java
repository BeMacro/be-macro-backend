package com.bemacro.datasource.model.dto.response;

import com.bemacro.messaging.event.HistoryEventType;
import com.bemacro.messaging.event.HistoryStatus;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for activity log entries
 */
@Value
@Builder
public class HistoryResponse {
    UUID id;
    UUID datasourceId;
    HistoryEventType eventType;
    HistoryStatus status;
    String message;
    String endpoint;
    Long durationMs;
    Instant occurredAt;
    String triggerUser;
}
