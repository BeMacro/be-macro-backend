package com.bemacro.dora.presentation.dto.cicd;

import java.time.Instant;
import java.util.List;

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
