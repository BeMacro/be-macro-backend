package com.bemacro.datasource.infrastructure.adapter.integration;

import com.bemacro.datasource.application.port.output.HistoryPort;
import com.bemacro.datasource.application.service.DatasourceHistoryService;
import com.bemacro.datasource.model.enums.HistoryEventType;
import com.bemacro.datasource.model.enums.HistoryStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class HistoryPortAdapter implements HistoryPort {

    private final DatasourceHistoryService historyService;

    @Override
    public void recordEvent(UUID datasourceId, HistoryEventType eventType, HistoryStatus status,
                            String message, Instant startTime) {
        long durationMs = java.time.Duration.between(startTime, Instant.now()).toMillis();
        historyService.recordEvent(datasourceId, eventType, status, message, null, durationMs, "system");
    }
}