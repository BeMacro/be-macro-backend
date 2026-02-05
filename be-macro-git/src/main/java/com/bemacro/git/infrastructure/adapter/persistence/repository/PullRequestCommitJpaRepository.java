package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestCommitJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for PullRequestCommitJpaEntity.
 *
 * @author Ömer Karabaş
 */
@Repository
public interface PullRequestCommitJpaRepository extends JpaRepository<PullRequestCommitJpaEntity, UUID> {

    /**
     * Find all commit relationships for a PR, ordered by orderIndex.
     */
    List<PullRequestCommitJpaEntity> findByPrIdOrderByOrderIndexAsc(UUID prId);

    /**
     * Find all PR relationships for a specific commit.
     */
    List<PullRequestCommitJpaEntity> findByCommitSha(String commitSha);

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
     * Count commits in a PR.
     */
    long countByPrId(UUID prId);
}
