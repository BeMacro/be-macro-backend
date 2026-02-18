package com.bemacro.widgetexport.application.model;

import com.bemacro.widgetexport.domain.enums.ExportFormat;
import com.bemacro.widgetexport.domain.enums.ExportStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record ExportStatusResponse(
        UUID jobId,
        ExportStatus status,
        ExportFormat format,
        String fileName,
        Long fileSize,
        Integer rowCount,
        boolean pinned,
        Instant startedAt,
        Instant completedAt,
        Long durationMs,
        String errorMessage
) {}
