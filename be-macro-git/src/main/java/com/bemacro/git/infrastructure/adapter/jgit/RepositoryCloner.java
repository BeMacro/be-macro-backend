package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.exception.RepositoryCloneException;
import com.bemacro.git.infrastructure.config.JGitConfiguration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.CloneCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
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
                    .setNoCheckout(config.isNoCheckout());
            
            // Add authentication if token provided
            if (authToken != null && !authToken.isBlank()) {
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

    /**
     * Deletes a cloned repository from the filesystem.
     *
     * @param repositoryPath path to the repository
     */
    public void deleteRepository(String repositoryPath) {
        if (repositoryPath == null) {
            return;
        }
        
        Path path = Path.of(repositoryPath);
        if (!Files.exists(path)) {
            return;
        }
        
        log.info("Deleting repository: {}", repositoryPath);
        
        try (Stream<Path> walk = Files.walk(path)) {
            walk.sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
            log.debug("Repository deleted: {}", repositoryPath);
        } catch (IOException e) {
            log.error("Failed to delete repository: {}", repositoryPath, e);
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
