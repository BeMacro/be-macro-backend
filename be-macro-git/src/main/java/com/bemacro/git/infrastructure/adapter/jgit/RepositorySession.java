package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.exception.RepositoryCloneException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Manages temporary Git repository sessions with automatic cleanup.
 * 
 * Implements the Session pattern with try-with-resources for safe resource
 * management.
 * Each session clones a repository, provides access for operations, and
 * automatically
 * cleans up when closed.
 * 
 * Usage Example:
 * 
 * <pre>{@code
 * try (var session = repositorySession.create(url, token)) {
 *     String path = session.path();
 *     // Perform operations on cloned repository...
 * } // Repository automatically cleaned up here
 * }</pre>
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RepositorySession {

    private final RepositoryCloner repositoryCloner;

    /**
     * Creates a new repository session by cloning all branches.
     *
     * @param repositoryUrl the Git repository URL to clone
     * @param authToken     authentication token for private repositories (null for
     *                      public)
     * @return a session handle with automatic cleanup capability
     * @throws RepositoryCloneException if cloning fails
     */
    public SessionHandle create(String repositoryUrl, String authToken) {
        log.info("Creating repository session: {}", repositoryUrl);
        long startTime = System.currentTimeMillis();

        String path = null;

        try {
            path = repositoryCloner.cloneRepository(repositoryUrl, authToken);
            final long duration = System.currentTimeMillis() - startTime;
            final String finalPath = path;

            log.info("Session created: {} (clone: {} ms)", path, duration);

            return new SessionHandle(path, duration, () -> cleanup(finalPath));

        } catch (Exception e) {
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

    /**
     * Deletes the cloned repository from the filesystem.
     */
    private void cleanup(String path) {
        log.info("Closing repository session: {}", path);
        long startTime = System.currentTimeMillis();

        try {
            repositoryCloner.deleteRepository(path);
            long duration = System.currentTimeMillis() - startTime;
            log.info("Session closed successfully (cleanup: {} ms)", duration);

        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("SESSION CLEANUP FAILURE: {} - Failed after: {} ms", path, duration, e);
        }
    }

    /**
     * Handle for a cloned repository session with automatic cleanup.
     */
    public static final class SessionHandle implements AutoCloseable {

        private final String path;
        private final long cloneDurationMs;
        private final Runnable cleanup;
        private final org.eclipse.jgit.lib.Repository repository;

        SessionHandle(String path, long cloneDurationMs, Runnable cleanup) throws java.io.IOException {
            this.path = path;
            this.cloneDurationMs = cloneDurationMs;
            this.cleanup = cleanup;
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
         * Returns the JGit Repository object.
         */
        public org.eclipse.jgit.lib.Repository repository() {
            return repository;
        }

        /**
         * Returns the duration taken to clone the repository.
         */
        public long cloneDurationMs() {
            return cloneDurationMs;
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
