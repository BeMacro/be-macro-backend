package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.exception.RepositoryCloneException;
import com.bemacro.git.infrastructure.config.JGitConfiguration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Handles Git repository cloning and cleanup operations.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RepositoryCloner {

    private final JGitConfiguration config;

    /**
     * Clones a repository to a temporary directory.
     *
     * @param repositoryUrl the Git repository URL
     * @param authToken authentication token (null for public repos)
     * @return path to the cloned repository
     */
    public String cloneRepository(String repositoryUrl, String authToken) {
        String targetPath = generateClonePath();
        File targetDir = new File(targetPath);
        
        log.info("Cloning repository: {} to {}", repositoryUrl, targetPath);
        long startTime = System.currentTimeMillis();
        
        try {
            CloneCommand cloneCommand = Git.cloneRepository()
                    .setURI(repositoryUrl)
                    .setDirectory(targetDir)
                    .setCloneAllBranches(true)
                    .setNoCheckout(config.isNoCheckout())
                    .setTimeout(config.getCloneTimeoutSeconds());
            
            // Add authentication if token provided
            if (StringUtils.isNotBlank(authToken)) {
                cloneCommand.setCredentialsProvider(
                        new UsernamePasswordCredentialsProvider("token", authToken)
                );
            }
            
            try (Git git = cloneCommand.call()) {
                long duration = System.currentTimeMillis() - startTime;
                log.info("Repository cloned successfully in {} ms: {}", duration, targetPath);
                return targetPath;
            }
            
        } catch (GitAPIException e) {
            // Clean up on failure
            deleteRepository(targetPath);
            throw new RepositoryCloneException("Failed to clone repository: " + repositoryUrl, e);
        }
    }

    private static final long DELETE_RETRY_DELAY_MS = 250L;

    /**
     * Deletes a cloned repository from the filesystem.
     * Retries once after a short delay on partial failure (e.g. a file briefly
     * locked by an antivirus scan or a lingering file handle); if paths still
     * remain after the retry, they are reported at ERROR level so disk
     * leakage is visible instead of accumulating silently.
     *
     * @param repositoryPath path to the repository
     */
    public void deleteRepository(String repositoryPath) {
        if (Objects.isNull(repositoryPath)) {
            return;
        }

        Path path = Path.of(repositoryPath);
        if (!Files.exists(path)) {
            return;
        }

        log.info("Deleting repository: {}", repositoryPath);

        List<Path> remainingPaths = deleteRecursively(path);
        if (CollectionUtils.isNotEmpty(remainingPaths)) {
            log.warn("Repository deletion incomplete ({} path(s) remaining), retrying once: {}",
                    remainingPaths.size(), repositoryPath);
            waitBeforeRetry();
            remainingPaths = deleteRecursively(path);
        }

        if (CollectionUtils.isNotEmpty(remainingPaths)) {
            log.error("Repository deletion failed after retry — {} path(s) remain on disk and require manual cleanup: {}",
                    remainingPaths.size(), remainingPaths);
        } else {
            log.debug("Repository deleted: {}", repositoryPath);
        }
    }

    /**
     * Deletes the given directory tree, returning any paths that could not be deleted.
     */
    private List<Path> deleteRecursively(Path root) {
        List<Path> failedPaths = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted(Comparator.reverseOrder())
                    .forEach(candidate -> {
                        try {
                            Files.deleteIfExists(candidate);
                        } catch (IOException e) {
                            failedPaths.add(candidate);
                        }
                    });
        } catch (IOException e) {
            log.error("Failed to walk repository directory for deletion: {}", root, e);
            failedPaths.add(root);
        }
        return failedPaths;
    }

    private void waitBeforeRetry() {
        try {
            Thread.sleep(DELETE_RETRY_DELAY_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Generates a unique clone path.
     */
    private String generateClonePath() {
        String basePath = config.getBaseClonePath();
        
        // Ensure base directory exists
        File baseDir = new File(basePath);
        if (!baseDir.exists()) {
            baseDir.mkdirs();
        }
        
        return basePath + "/" + UUID.randomUUID();
    }
}
