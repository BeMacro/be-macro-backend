package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.integration.core.model.PullRequestState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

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

    Page<PullRequest> findByDatasourceId(UUID datasourceId, Pageable pageable);

    Page<PullRequest> findByDatasourceIdAndTargetRepoFullName(UUID datasourceId, String targetRepoFullName,
            Pageable pageable);

    List<PullRequest> findByDatasourceIdAndUpdatedAtAfter(UUID datasourceId, Instant after);

    List<PullRequest> findByDatasourceIdAndState(UUID datasourceId, PullRequestState state);

    List<PullRequest> findByCommitSha(String commitSha);

    List<PullRequest> findByDatasourceIdAndCreatedAtBetween(UUID datasourceId, Instant start, Instant end);

    List<PullRequest> findByDatasourceIdAndTargetRepoFullNameAndCreatedAtBetween(
            UUID datasourceId, String targetRepoFullName, Instant start, Instant end);

    long countByDatasourceId(UUID datasourceId);

    long countByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName);

    long countByDatasourceIdAndTargetRepoFullNameStartingWith(UUID datasourceId, String prefix);

    void deleteByDatasourceIdAndTargetRepoFullName(UUID datasourceId, String targetRepoFullName);

    void deleteByDatasourceId(UUID datasourceId);

    void deleteById(UUID id);

    void deleteAll(List<PullRequest> pullRequests);
}
