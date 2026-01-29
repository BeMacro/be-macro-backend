package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.PullRequestSyncState;

import java.util.Optional;
import java.util.UUID;

/**
 * Output port for PR sync state persistence.
 */
public interface PullRequestSyncStateRepository {

    PullRequestSyncState save(PullRequestSyncState state);

    Optional<PullRequestSyncState> findByDevelopmentAnalysisId(UUID developmentAnalysisId);

    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);
}
