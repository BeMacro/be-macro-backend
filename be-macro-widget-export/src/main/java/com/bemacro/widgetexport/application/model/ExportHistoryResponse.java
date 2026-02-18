package com.bemacro.widgetexport.application.model;

import com.bemacro.widgetexport.domain.enums.ExportFormat;
import com.bemacro.widgetexport.domain.enums.ExportStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record ExportHistoryResponse(
        UUID id,
        UUID exportJobId,
        String widgetType,
        ExportFormat format,
        ExportStatus status,
        Integer rowCount,
        Long fileSize,
        Long durationMs,
        Instant occurredAt,
        String errorMessage
) {}
