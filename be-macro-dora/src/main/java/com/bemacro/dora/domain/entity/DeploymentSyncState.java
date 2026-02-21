package com.bemacro.dora.domain.entity;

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
public class DeploymentSyncState {
    private UUID id;
    private UUID doraAnalysisId;
    private Instant lastSyncAt;
    private Instant lastDeploymentAt;
    private String status; // IDLE, RUNNING, FAILED
    private String lastError;
    private Integer lastSyncCount;
}
