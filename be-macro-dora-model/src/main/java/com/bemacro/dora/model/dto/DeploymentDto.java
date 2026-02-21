package com.bemacro.dora.model.dto;

import com.bemacro.dora.model.enums.DeploymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Deployment DTO for external consumption.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeploymentDto {

    private UUID id;
    private String externalId;
    private String environment;
    private DeploymentStatus status;
    private Instant startedAt;
    private Instant completedAt;
    private String commitSha;
    private String pipelineName;
    private String pipelineRunId;
    private String triggeredBy;
}
