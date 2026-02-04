package com.bemacro.git.domain.query;

import lombok.Builder;
import lombok.Getter;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Rich filter criteria for commits.
 * Used for both widget data (filtering charts/tables) and sync operations
 * (incremental fetch, bulk delete).
 * One criteria object, one specification – no scattered JPA method names.
 *
 * Branch: use {@link #branchName} for exact filter (e.g. dropdown selection),
 * {@link #branchNameContains} for free-text search (LIKE).
 * Excluded: use {@link #excludeExcludedCommits} to hide excluded, or
 * {@link #includeOnlyExcludedCommits} to show only excluded.
 * Author: use {@link #authorEmails} to return only commits whose author email
 * is in the given set (e.g. filter by contributor).
 */
@Getter
@Builder
public class CommitFilterCriteria {

    /** Single analysis scope. */
    private final UUID developmentAnalysisId;

    /** Multiple analyses (e.g. multiple orgs/repos) – IN clause. */
    private final Set<UUID> developmentAnalysisIds;

    /** Exact repository (e.g. "org/repo"). */
    private final String repositoryFullName;

    /** Multiple repositories – IN clause. */
    private final Set<String> repositoryFullNames;

    /** Repository prefix (e.g. "org/" for all repos in org). */
    private final String repositoryFullNamePrefix;

    /** Author date range (inclusive). */
    private final Instant authorDateFrom;
    private final Instant authorDateTo;

    /** Filter by author emails (IN clause). */
    private final Set<String> authorEmails;

    /** Single commit by SHA. */
    private final String commitSha;

    /** Multiple SHAs (IN clause) – e.g. list of commit IDs to fetch. */
    private final Set<String> commitShas;

    /** Commit SHA starts with (LIKE value%). */
    private final String commitShaStartsWith;

    /** Message contains – free-text search (ILIKE %value%). */
    private final String messageContains;

    /** Exact branch name – filter (e.g. selected branch). */
    private final String branchName;

    /** Branch name search – free-text (LIKE %value%). */
    private final String branchNameContains;

    /** Branch name prefix (starts with). */
    private final String branchNamePrefix;

    /** Filter by merge commits only / exclude merge commits. */
    private final Boolean isMergeCommit;

    /** Filter by revert commits only. */
    private final Boolean isRevertCommit;

    /** Filter by reverted commits (reverted by another commit). */
    private final Boolean isReverted;

    /**
     * When true, exclude commits that are in excluded_commits for this analysis.
     */
    private final Boolean excludeExcludedCommits;

    /**
     * When true, return only commits that are in excluded_commits (requires
     * analysis scope).
     */
    private final Boolean includeOnlyExcludedCommits;

    /** Sort field (e.g. "authorDate", "sha"). */
    private final String sortBy;

    /** Sort direction: "ASC" or "DESC". */
    private final String sortDirection;

    /**
     * Builds a Sort from criteria sort fields, or null if not set.
     */
    public Sort toSort() {
        if (sortBy == null || sortBy.isBlank()) {
            return Sort.unsorted();
        }
        Sort.Direction direction = "DESC".equalsIgnoreCase(sortDirection) ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(direction, sortBy);
    }

    public static CommitFilterCriteria byAnalysis(UUID developmentAnalysisId) {
        return CommitFilterCriteria.builder()
                .developmentAnalysisId(developmentAnalysisId)
                .build();
    }

    public static CommitFilterCriteria byAnalyses(Set<UUID> developmentAnalysisIds) {
        return CommitFilterCriteria.builder()
                .developmentAnalysisIds(developmentAnalysisIds)
                .build();
    }

    public static CommitFilterCriteria byAnalysisAndRepo(UUID developmentAnalysisId, String repositoryFullName) {
        return CommitFilterCriteria.builder()
                .developmentAnalysisId(developmentAnalysisId)
                .repositoryFullName(repositoryFullName)
                .build();
    }

    public static CommitFilterCriteria byAnalysisAndDateRange(UUID developmentAnalysisId, Instant from, Instant to) {
        return CommitFilterCriteria.builder()
                .developmentAnalysisId(developmentAnalysisId)
                .authorDateFrom(from)
                .authorDateTo(to)
                .build();
    }

    /**
     * Analysis scope + only commits whose author email is in the given set.
     */
    public static CommitFilterCriteria byAnalysisAndAuthorEmails(UUID developmentAnalysisId, Set<String> authorEmails) {
        return CommitFilterCriteria.builder()
                .developmentAnalysisId(developmentAnalysisId)
                .authorEmails(authorEmails != null ? authorEmails : Set.of())
                .build();
    }

    public static CommitFilterCriteria bySha(String sha) {
        return CommitFilterCriteria.builder()
                .commitSha(sha)
                .build();
    }

    public static CommitFilterCriteria byRepositoryFullName(String repositoryFullName) {
        return CommitFilterCriteria.builder()
                .repositoryFullName(repositoryFullName)
                .build();
    }
}
