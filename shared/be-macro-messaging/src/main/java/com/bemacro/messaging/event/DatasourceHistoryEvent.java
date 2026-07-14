package com.bemacro.messaging.event;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.time.Instant;
import java.util.UUID;

/**
 * Event for recording datasource activity history.
 * Published to RabbitMQ and consumed to persist history records.
 */
@Value
@Builder
@Jacksonized
public class DatasourceHistoryEvent {
    
    UUID datasourceId;
    HistoryEventType eventType;
    HistoryStatus status;
    String message;
    String endpoint;
    Long durationMs;
    String triggerUser;
    String errorDetails;
    Instant occurredAt;
}
