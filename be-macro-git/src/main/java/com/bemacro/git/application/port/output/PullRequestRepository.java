package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.integration.core.model.PullRequestState;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for PullRequest persistence.
 */
public interface PullRequestRepository {

    PullRequest save(PullRequest pullRequest);

    List<PullRequest> saveAll(List<PullRequest> pullRequests);

    Optional<PullRequest> findById(UUID id);

    Optional<PullRequest> findByDatasourceIdAndExternalId(UUID datasourceId, String externalId);

    List<PullRequest> findByDatasourceId(UUID datasourceId);

    List<PullRequest> findByDatasourceIdAndUpdatedAtAfter(UUID datasourceId, Instant after);

    List<PullRequest> findByDatasourceIdAndState(UUID datasourceId, PullRequestState state);

    List<PullRequest> findByCommitSha(String commitSha);

    long countByDatasourceId(UUID datasourceId);

    void deleteByDatasourceId(UUID datasourceId);
}
