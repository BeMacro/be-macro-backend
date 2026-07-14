package com.bemacro.dora.presentation.dto.cicd;

import java.time.Instant;
import java.util.Map;

public record DeploymentResponse(
    String externalId,
    String environment,
    String status,
    Instant startedAt,
    Instant completedAt,
    String commitSha,
    String pipelineName,
    String pipelineRunId,
    String triggeredBy,
    Map<String, Object> metadata
) {}
