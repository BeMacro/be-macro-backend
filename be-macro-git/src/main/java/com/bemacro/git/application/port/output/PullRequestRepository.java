package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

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

    Optional<PullRequest> findByDevelopmentAnalysisIdAndExternalId(UUID analysisId, String externalId);

    /**
     * Finds pull requests by filter criteria with pagination.
     */
    Page<PullRequest> find(PullRequestFilterCriteria criteria, Pageable pageable);

    /**
     * Counts pull requests matching the filter criteria.
     */
    long count(PullRequestFilterCriteria criteria);

    List<PullRequest> findByCommitSha(String commitSha);

    void deleteByDevelopmentAnalysisIdAndTargetRepoFullName(UUID analysisId, String targetRepoFullName);

    void deleteByDevelopmentAnalysisId(UUID analysisId);

    void deleteById(UUID id);

    void deleteAll(List<PullRequest> pullRequests);
}
