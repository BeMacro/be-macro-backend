package com.bemacro.datasource.model.dto.response;

import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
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
