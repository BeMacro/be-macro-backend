package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.PullRequestCommit;

import java.util.List;
import java.util.UUID;

/**
 * Repository interface for PullRequestCommit junction entity.
 * Manages the many-to-many relationship between PRs and Commits with order.
 *
 * @author Ömer Karabaş
 */
public interface PullRequestCommitRepository {

    /**
     * Save a PR-Commit relationship.
     */
    PullRequestCommit save(PullRequestCommit relationship);

    /**
     * Save multiple PR-Commit relationships.
     */
    List<PullRequestCommit> saveAll(List<PullRequestCommit> relationships);

    /**
     * Find all commit relationships for a PR, ordered by orderIndex.
     */
    List<PullRequestCommit> findByPrIdOrderByOrderIndexAsc(UUID prId);

    /**
     * Delete all relationships for a PR.
     */
    void deleteByPrId(UUID prId);

    /**
     * Count commits in a PR.
     */
    long countByPrId(UUID prId);
}
