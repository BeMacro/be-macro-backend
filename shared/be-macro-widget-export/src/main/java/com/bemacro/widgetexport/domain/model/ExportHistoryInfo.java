package com.bemacro.widgetexport.domain.model;

import com.bemacro.widgetexport.domain.enums.ExportFormat;
import com.bemacro.widgetexport.domain.enums.ExportStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder(toBuilder = true)
public record ExportHistoryInfo(
        UUID id,
        UUID exportJobId,
        UUID analysisId,
        String widgetType,
        ExportFormat format,
        ExportStatus status,
        Integer rowCount,
        Long fileSize,
        Long durationMs,
        Instant occurredAt,
        String createdBy,
        String errorMessage
) {}
