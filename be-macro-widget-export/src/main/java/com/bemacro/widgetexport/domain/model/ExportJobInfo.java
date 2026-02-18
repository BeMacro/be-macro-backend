package com.bemacro.widgetexport.domain.model;

import com.bemacro.widgetexport.domain.enums.ExportFormat;
import com.bemacro.widgetexport.domain.enums.ExportStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder(toBuilder = true)
public record ExportJobInfo(
        UUID id,
        UUID analysisId,
        String widgetType,
        ExportFormat format,
        ExportStatus status,
        String fileName,
        Long fileSize,
        String contentType,
        Integer rowCount,
        String createdBy,
        boolean pinned,
        Instant startedAt,
        Instant completedAt,
        Long durationMs,
        String errorMessage,
        String filtersJson,
        Instant createdAt,
        Instant updatedAt
) {}
