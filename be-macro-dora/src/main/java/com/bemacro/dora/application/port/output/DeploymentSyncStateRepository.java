package com.bemacro.dora.application.port.output;

import com.bemacro.dora.domain.entity.DeploymentSyncState;

import java.util.Optional;
import java.util.UUID;

public interface DeploymentSyncStateRepository {

    DeploymentSyncState save(DeploymentSyncState syncState);

    Optional<DeploymentSyncState> findByDoraAnalysisId(UUID doraAnalysisId);
}