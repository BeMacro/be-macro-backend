package com.bemacro.integration.core.presentation.model.cicd;

import java.time.Instant;
import java.util.Map;

/**
 * Canonical deployment response from CI/CD platforms.
 */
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
