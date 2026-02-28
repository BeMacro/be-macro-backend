package com.bemacro.git.infrastructure.adapter.persistence;

import com.bemacro.git.domain.entity.ExcludedCommit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Repository for managing excluded commits per analysis.
 */
@Repository
public interface ExcludedCommitRepository extends JpaRepository<ExcludedCommit, Long> {

    /**
     * Find all excluded commits for an analysis.
     */
    List<ExcludedCommit> findByAnalysisId(UUID analysisId);

    /**
     * Get just the commit SHAs for an analysis (for filtering).
     */
    @Query("SELECT e.commitSha FROM ExcludedCommit e WHERE e.analysisId = :analysisId")
    Set<String> findCommitShasByAnalysisId(UUID analysisId);

    /**
     * Find a specific excluded commit.
     */
    Optional<ExcludedCommit> findByAnalysisIdAndCommitSha(UUID analysisId, String commitSha);

    /**
     * Check if a commit is excluded.
     */
    boolean existsByAnalysisIdAndCommitSha(UUID analysisId, String commitSha);

    /**
     * Delete (re-include) a commit.
     */
    void deleteByAnalysisIdAndCommitSha(UUID analysisId, String commitSha);

    /**
     * Count excluded commits for an analysis.
     */
    long countByAnalysisId(UUID analysisId);

    /**
     * Delete all excluded commits for an analysis (used by hard reset).
     */
    void deleteByAnalysisId(UUID analysisId);
}
