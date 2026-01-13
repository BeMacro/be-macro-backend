package com.bemacro.platform.history.dto;

import com.bemacro.platform.history.domain.enums.HistoryEventType;
import com.bemacro.platform.history.domain.enums.HistoryStatus;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.UUID;

@Value
@Builder
public class HistoryResponse {
    UUID id;
    UUID datasourceId;
    HistoryEventType eventType;
    HistoryStatus status;
    String message;
    Instant occurredAt;
    String triggerUser;
}
