package com.bemacro.git.domain.port.output;

import com.bemacro.git.domain.entity.Commit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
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
     * Finds all commits for a datasource.
     */
    List<Commit> findByDatasourceId(UUID datasourceId);

    /**
     * Finds all commits for a datasource with pagination.
     */
    Page<Commit> findByDatasourceId(UUID datasourceId, Pageable pageable);

    /**
     * Finds commits for a datasource and repository with pagination.
     */
    Page<Commit> findByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName,
            Pageable pageable);

    /**
     * Checks if a commit exists.
     */
    boolean existsBySha(String sha);

    /**
     * Deletes a commit by SHA.
     */
    void deleteBySha(String sha);

    /**
     * Deletes commits for a datasource and repository.
     */
    void deleteByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName);

    /**
     * Deletes all commits for a datasource.
     */
    void deleteByDatasourceId(UUID datasourceId);

    /**
     * Counts commits by repository full name.
     */
    long countByRepositoryFullName(String repositoryFullName);

    /**
     * Counts commits by datasource ID.
     */
    long countByDatasourceId(UUID datasourceId);

    /**
     * Counts commits by datasource ID and repository full name.
     */
    long countByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName);

    /**
     * Counts commits by datasource ID and repository full name prefix.
     */
    long countByDatasourceIdAndRepositoryFullNameStartingWith(UUID datasourceId, String prefix);

    /**
     * Finds all commit SHAs for a datasource (for incremental sync).
     * Returns only SHAs to minimize memory usage.
     */
    java.util.Set<String> findShasByDatasourceId(UUID datasourceId);

    /**
     * Finds all commit SHAs for a datasource and repository.
     */
    java.util.Set<String> findShasByDatasourceIdAndRepositoryFullName(UUID datasourceId, String repositoryFullName);

    /**
     * Finds commits by development analysis ID and date range.
     */
    List<Commit> findByDevelopmentAnalysisIdAndDateRange(UUID analysisId, Instant startDate, Instant endDate);

    /**
     * Finds commits by development analysis ID.
     */
    List<Commit> findByDevelopmentAnalysisId(UUID analysisId);

    /**
     * Finds commits by analysis ID and author date range.
     */
    List<Commit> findByAnalysisIdAndAuthorDateBetween(UUID analysisId, Instant start, Instant end);
}
