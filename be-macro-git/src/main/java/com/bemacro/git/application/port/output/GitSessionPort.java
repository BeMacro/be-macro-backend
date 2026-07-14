package com.bemacro.git.application.port.output;

import com.bemacro.git.application.dto.BlameCacheStats;
import com.bemacro.git.application.dto.CommitAnalysisResult;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.exception.RepositoryCloneException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Port for opening an analysis session over a cloned Git repository and
 * performing commit discovery / analysis without leaking the JGit adapter types
 * into the application layer.
 * <p>
 * A session is an {@link AutoCloseable} handle: callers should use
 * try-with-resources so the cloned repository is cleaned up automatically.
 */
public interface GitSessionPort {

    /**
     * Clones (or opens) the repository identified by {@code repositoryUrl} and
     * returns a session handle bound to it.
     *
     * @param repositoryUrl Git repository URL to clone
     * @param authToken     auth token for private repositories ({@code null} for public)
     * @return a session handle, never {@code null}
     * @throws RepositoryCloneException if cloning fails
     */
    GitAnalysisSession openSession(String repositoryUrl, String authToken);

    /**
     * Session-bound handle exposing repository analysis operations. The
     * underlying JGit {@code Repository} and blame cache are owned by the
     * implementation and never leak to the application layer.
     */
    interface GitAnalysisSession extends AutoCloseable {

        /**
         * @return duration of the clone operation in milliseconds
         */
        long cloneDurationMs();

        /**
         * Discovers all commits within a date range across all branches
         * (branch-agnostic).
         *
         * @return list of commit SHAs in date range
         */
        List<String> discoverCommitsByDateRange(Instant startDate, Instant endDate);

        /**
         * Analyzes a single commit with file changes and blame data.
         *
         * @param repositoryFullName full repository name (e.g. "owner/repo")
         * @param repositoryUrl      original repository URL
         * @param commitSha          commit SHA to analyze
         * @param datasourceId       datasource this commit belongs to
         * @param analysisId         analysis this commit belongs to
         * @return analyzed commit plus any file-level failures
         */
        CommitAnalysisResult analyzeCommit(String repositoryFullName,
                                           String repositoryUrl,
                                           String commitSha,
                                           UUID datasourceId,
                                           UUID analysisId);

        /**
         * Analyzes only commit metadata without file changes. Used as a fallback
         * when full blame analysis fails so the commit is still captured.
         *
         * @return commit with metadata only (empty file changes)
         */
        Commit analyzeCommitMetadataOnly(String repositoryFullName,
                                         String repositoryUrl,
                                         String commitSha,
                                         UUID datasourceId,
                                         UUID analysisId);

        /**
         * @return snapshot of the session-scoped blame cache statistics
         */
        BlameCacheStats blameCacheStats();

        @Override
        void close();
    }
}