package com.bemacro.platform.history.event;

import com.bemacro.platform.history.domain.enums.HistoryEventType;
import com.bemacro.platform.history.domain.enums.HistoryStatus;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
@Builder
public class DatasourceHistoryEvent {
    UUID datasourceId;
    HistoryEventType eventType;
    HistoryStatus status;
    String message;
    String metadataJson;
    String triggerUser;

    @Builder.Default
    Instant occurredAt = Instant.now();
}
