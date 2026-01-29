package com.bemacro.git.domain.port.output;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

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
    Page<Commit> find(CommitFilterCriteria criteria, Pageable pageable);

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
     * Deletes commits for a development analysis and repository.
     */
    void deleteByDevelopmentAnalysisIdAndRepositoryFullName(UUID developmentAnalysisId, String repositoryFullName);

    /**
     * Deletes all commits for a development analysis.
     */
    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);

    /**
     * Counts commits by repository full name.
     */
    long countByRepositoryFullName(String repositoryFullName);

    /**
     * Finds commit SHAs matching the criteria (widget or sync).
     * One criteria, one spec – use {@link com.bemacro.git.domain.query.CommitFilterCriteria#byAnalysis(UUID)}
     * or {@link com.bemacro.git.domain.query.CommitFilterCriteria#byAnalysisAndRepo(UUID, String)} for sync.
     */
    java.util.Set<String> findShas(CommitFilterCriteria criteria);

    /**
     * Finds all commit SHAs for a development analysis (for incremental sync).
     * @deprecated Prefer {@link #findShas(CommitFilterCriteria)} with {@link com.bemacro.git.domain.query.CommitFilterCriteria#byAnalysis(UUID)}.
     */
    @Deprecated
    java.util.Set<String> findShasByDevelopmentAnalysisId(UUID developmentAnalysisId);

    /**
     * Finds all commit SHAs for a development analysis and repository.
     * @deprecated Prefer {@link #findShas(CommitFilterCriteria)} with {@link com.bemacro.git.domain.query.CommitFilterCriteria#byAnalysisAndRepo(UUID, String)}.
     */
    @Deprecated
    java.util.Set<String> findShasByDevelopmentAnalysisIdAndRepositoryFullName(UUID developmentAnalysisId, String repositoryFullName);
}
