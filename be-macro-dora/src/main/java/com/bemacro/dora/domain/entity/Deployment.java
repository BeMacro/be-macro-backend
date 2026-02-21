package com.bemacro.dora.domain.entity;

import com.bemacro.dora.model.enums.DeploymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Deployment {
    private UUID id;
    private UUID doraAnalysisId;
    private String externalId;
    private String environment;
    private DeploymentStatus status;
    private Instant startedAt;
    private Instant completedAt;
    private String commitSha;
    private String pipelineName;
    private String pipelineRunId;
    private String triggeredBy;
    private String rawJson;
    private Instant createdAt;
    private Instant updatedAt;
}
