package com.bemacro.git.domain.port.output;

import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.query.CommitFilterCriteria;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for commit persistence operations.
 *
 * @author Ömer Karabaş
 */
public interface CommitRepository {

    /**
     * Saves a commit.
     */
    Commit save(Commit commit);

    /**
     * Saves multiple commits.
     */
    List<Commit> saveAll(List<Commit> commits);

    /**
     * Finds a commit by SHA.
     */
    Optional<Commit> findBySha(String sha);

    /**
     * Finds commits by filter criteria with pagination.
     */
    PortPage<Commit> find(CommitFilterCriteria criteria, PortPageable pageable);

    /**
     * Finds all commits matching the filter criteria without pagination.
     */
    List<Commit> findAll(CommitFilterCriteria criteria);

    /**
     * Counts commits matching the filter criteria.
     */
    long count(CommitFilterCriteria criteria);

    /**
     * Checks if a commit exists.
     */
    boolean existsBySha(String sha);

    /**
     * Deletes a commit by SHA.
     */
    void deleteBySha(String sha);

    /**
     * Deletes all commits (and file changes) for the given development analysis id.
     */
    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);

    /**
     * Finds commit SHAs matching the criteria (widget or sync).
     * Use {@link com.bemacro.git.domain.query.CommitFilterCriteria#byAnalysis(UUID)}
     * or {@link com.bemacro.git.domain.query.CommitFilterCriteria#byAnalysisAndRepo(UUID, String)} for sync.
     */
    java.util.Set<String> findShas(CommitFilterCriteria criteria);

    /**
     * Finds commits that need metrics calculation.
     * Returns commits where metricsCalculatedAt is null or configHash doesn't match.
     *
     * @param developmentAnalysisId the analysis ID
     * @param expectedConfigHash    the current config hash
     * @param limit                 max number of commits to return
     * @return list of commits needing metrics calculation
     */
    List<Commit> findCommitsNeedingMetricsCalculation(UUID developmentAnalysisId, String expectedConfigHash, int limit);
}
