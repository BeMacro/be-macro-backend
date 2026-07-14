package com.bemacro.datasource.application.port.output;

import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;

import java.time.Instant;
import java.util.UUID;

public interface HistoryPort {

    void recordEvent(UUID datasourceId, HistoryEventType eventType, HistoryStatus status,
                     String message, Instant startTime);
}
