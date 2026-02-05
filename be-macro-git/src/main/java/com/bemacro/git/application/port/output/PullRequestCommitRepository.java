package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.PullRequestCommit;

import java.util.List;
import java.util.Optional;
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
     * Find by ID.
     */
    Optional<PullRequestCommit> findById(UUID id);

    /**
     * Find all commit relationships for a PR, ordered by orderIndex.
     */
    List<PullRequestCommit> findByPrIdOrderByOrderIndexAsc(UUID prId);

    /**
     * Find all PR relationships for a specific commit.
     */
    List<PullRequestCommit> findByCommitSha(String commitSha);

    /**
     * Check if a relationship exists.
     */
    boolean existsByPrIdAndCommitSha(UUID prId, String commitSha);

    /**
     * Delete all relationships for a PR.
     */
    void deleteByPrId(UUID prId);

    /**
     * Delete a specific relationship.
     */
    void deleteByPrIdAndCommitSha(UUID prId, String commitSha);

    /**
     * Delete by ID.
     */
    void deleteById(UUID id);

    /**
     * Count commits in a PR.
     */
    long countByPrId(UUID prId);
}
