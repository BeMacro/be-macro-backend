package com.bemacro.integration.core.presentation.model.cicd;

import java.time.Instant;
import java.util.List;

/**
 * Canonical pipeline run response from CI/CD platforms.
 */
public record PipelineRunResponse(
    String externalId,
    String pipelineName,
    String status,
    Instant startedAt,
    Instant completedAt,
    String commitSha,
    String branch,
    String triggerType,
    List<PipelineStageResponse> stages
) {}
