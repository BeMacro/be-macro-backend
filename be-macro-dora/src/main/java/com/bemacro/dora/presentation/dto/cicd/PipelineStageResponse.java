package com.bemacro.dora.presentation.dto.cicd;

import java.time.Instant;

public record PipelineStageResponse(
    String name,
    String status,
    Instant startedAt,
    Instant completedAt
) {}
