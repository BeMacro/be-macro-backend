package com.bemacro.datasource.event;

import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import lombok.Builder;
import lombok.Value;

import java.util.UUID;

/**
 * Event for recording datasource activity history
 */
@Value
@Builder
public class DatasourceHistoryEvent {
    UUID datasourceId;
    HistoryEventType eventType;
    HistoryStatus status;
    String message;
    String endpoint;
    Long durationMs;
    String triggerUser;
    String errorDetails;
}
