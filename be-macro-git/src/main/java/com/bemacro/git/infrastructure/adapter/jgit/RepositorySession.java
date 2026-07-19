package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.application.dto.BlameCacheStats;
import com.bemacro.git.application.dto.CommitAnalysisResult;
import com.bemacro.git.application.port.output.GitSessionPort;
import com.bemacro.git.domain.exception.RepositoryCloneException;
import com.bemacro.git.infrastructure.adapter.jgit.parser.BlameResultCache;
import com.bemacro.git.infrastructure.config.JGitConfiguration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Manages temporary Git repository sessions with automatic cleanup.
 *
 * Implements the Session pattern with try-with-resources for safe resource
 * management. Each session clones a repository, provides access for operations,
 * and automatically cleans up when closed.
 * <p>
 * Implements {@link GitSessionPort} so the application layer can obtain an
 * analysis session without depending on JGit; the underlying JGit
 * {@code Repository} and blame cache are owned by the {@link SessionHandle}.
 * Also implements {@link SessionFactory} for backward compatibility with
 * infrastructure-level callers/tests.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RepositorySession implements SessionFactory, GitSessionPort {

    private final RepositoryCloner repositoryCloner;
    private final JGitConfiguration config;
    private final CommitAnalyzer commitAnalyzer;

    /**
     * Creates a new repository session by cloning all branches.
     *
     * @param repositoryUrl the Git repository URL to clone
     * @param authToken     authentication token for private repositories (null for
     *                      public)
     * @return a session handle with automatic cleanup capability
     * @throws RepositoryCloneException if cloning fails
     */
    public RepositorySession.SessionHandle create(String repositoryUrl, String authToken) {
        log.info("Creating repository session: {}", repositoryUrl);
        long startTime = System.currentTimeMillis();

        String path = null;

        try {
            path = repositoryCloner.cloneRepository(repositoryUrl, authToken);
            final long duration = System.currentTimeMillis() - startTime;
            final String finalPath = path;

            log.info("Session created: {} (clone: {} ms)", path, duration);

            BlameResultCache blameCache = new BlameResultCache(config.getMaxBlameCacheEntries());

            return new SessionHandle(path, duration, () -> cleanup(finalPath), commitAnalyzer, blameCache);

        } catch (IOException | RuntimeException e) {
            // Clean up on failure
            if (path != null) {
                cleanup(path);
            }

            long duration = System.currentTimeMillis() - startTime;
            String message = String.format("Failed to create session: %s", repositoryUrl);
            log.error("{} - Failed after: {} ms", message, duration, e);
            throw new RepositoryCloneException(message, e);
        }
    }

    @Override
    public GitAnalysisSession openSession(String repositoryUrl, String authToken) {
        return create(repositoryUrl, authToken);
    }

    /**
     * Deletes the cloned repository from the filesystem.
     * Skipped when {@code jgit.cleanup-after-analysis} is disabled (e.g. for local debugging).
     */
    private void cleanup(String path) {
        if (!config.isCleanupAfterAnalysis()) {
            log.info("Cleanup disabled (jgit.cleanup-after-analysis=false), keeping repository: {}", path);
            return;
        }

        log.info("Closing repository session: {}", path);
        long startTime = System.currentTimeMillis();

        try {
            repositoryCloner.deleteRepository(path);
            long duration = System.currentTimeMillis() - startTime;
            log.info("Session closed successfully (cleanup: {} ms)", duration);

        } catch (RuntimeException e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("SESSION CLEANUP FAILURE: {} - Failed after: {} ms", path, duration, e);
        }
    }

    /**
     * Handle for a cloned repository session with automatic cleanup. Implements
     * {@link GitSessionPort.GitAnalysisSession} so the application layer can drive
     * commit analysis without touching JGit types, while still exposing the raw
     * JGit {@code Repository} for infrastructure-level callers.
     */
    public static final class SessionHandle implements GitSessionPort.GitAnalysisSession {

        private final String path;
        private final long cloneDurationMs;
        private final Runnable cleanup;
        private final org.eclipse.jgit.lib.Repository repository;
        private final CommitAnalyzer commitAnalyzer;
        private final BlameResultCache blameCache;

        SessionHandle(String path, long cloneDurationMs, Runnable cleanup,
                      CommitAnalyzer commitAnalyzer, BlameResultCache blameCache) throws java.io.IOException {
            this.path = path;
            this.cloneDurationMs = cloneDurationMs;
            this.cleanup = cleanup;
            this.commitAnalyzer = commitAnalyzer;
            this.blameCache = blameCache;
            this.repository = new org.eclipse.jgit.storage.file.FileRepositoryBuilder()
                    .setGitDir(new java.io.File(path, ".git"))
                    .readEnvironment()
                    .findGitDir()
                    .build();
        }

        /**
         * Returns the local filesystem path to the cloned repository.
         */
        public String path() {
            return path;
        }

        /**
         * Returns the JGit Repository object. Infrastructure-only: application
         * layer must use the port methods instead.
         */
        public org.eclipse.jgit.lib.Repository repository() {
            return repository;
        }

        @Override
        public long cloneDurationMs() {
            return cloneDurationMs;
        }

        @Override
        public List<String> discoverCommitsByDateRange(Instant startDate, Instant endDate) {
            return commitAnalyzer.discoverCommitsByDateRange(repository, startDate, endDate);
        }

        @Override
        public CommitAnalysisResult analyzeCommit(String repositoryFullName,
                                                  String repositoryUrl,
                                                  String commitSha,
                                                  UUID datasourceId,
                                                  UUID analysisId) {
            CommitAnalyzer.CommitAnalysisResult result = commitAnalyzer.analyzeCommit(
                    repository, repositoryFullName, repositoryUrl, commitSha, datasourceId, analysisId, blameCache);
            return new CommitAnalysisResult(result.commit(), result.fileFailures());
        }

        @Override
        public com.bemacro.git.domain.entity.Commit analyzeCommitMetadataOnly(String repositoryFullName,
                                                                              String repositoryUrl,
                                                                              String commitSha,
                                                                              UUID datasourceId,
                                                                              UUID analysisId) {
            return commitAnalyzer.analyzeCommitMetadataOnly(
                    repository, repositoryFullName, repositoryUrl, commitSha, datasourceId, analysisId);
        }

        @Override
        public BlameCacheStats blameCacheStats() {
            return new BlameCacheStats(blameCache.getHits(), blameCache.getMisses(), blameCache.size());
        }

        @Override
        public void close() {
            if (repository != null) {
                repository.close();
            }
            cleanup.run();
        }

        @Override
        public String toString() {
            return String.format("SessionHandle[path=%s, cloneTime=%dms]", path, cloneDurationMs);
        }
    }
}