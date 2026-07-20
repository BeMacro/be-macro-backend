package com.bemacro.git.application.port.output;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;

import java.util.Collection;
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
     * Batch lookup, used during sync to avoid one query per PR in the incoming batch.
     */
    List<PullRequest> findByDevelopmentAnalysisIdAndExternalIdIn(UUID analysisId, Collection<String> externalIds);

    /**
     * Finds pull requests by filter criteria with pagination.
     */
    PortPage<PullRequest> find(PullRequestFilterCriteria criteria, PortPageable pageable);

    /**
     * Finds all pull requests matching the filter criteria without pagination.
     */
    List<PullRequest> findAll(PullRequestFilterCriteria criteria);

    /**
     * Counts pull requests matching the filter criteria.
     */
    long count(PullRequestFilterCriteria criteria);

    /**
     * Deletes all PRs (and their reviews) for the given development analysis id.
     */
    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);

    void deleteById(UUID id);

    void deleteAll(List<PullRequest> pullRequests);
}
