package com.bemacro.widgetexport.application.model;

import com.bemacro.widgetexport.domain.enums.ExportStatus;
import lombok.Builder;

import java.util.UUID;

@Builder
public record ExportResponse(
        UUID jobId,
        ExportStatus status,
        String message
) {}
