package com.bemacro.integration.core.presentation.model.cicd;

import java.time.Instant;

/**
 * A single stage/step within a pipeline run.
 */
public record PipelineStageResponse(
    String name,
    String status,
    Instant startedAt,
    Instant completedAt
) {}
