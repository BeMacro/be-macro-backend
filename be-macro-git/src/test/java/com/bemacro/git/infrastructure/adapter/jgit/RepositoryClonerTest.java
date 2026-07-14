package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.exception.RepositoryCloneException;
import com.bemacro.git.infrastructure.config.JGitConfiguration;
import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies clone timeout wiring (P0-1) and delete resilience (P0-6), using a
 * local file-system source repository so the test is network-free and
 * deterministic in CI (no dependency on a real remote such as GitHub).
 */
class RepositoryClonerTest {

    @TempDir
    Path tempDir;

    private Path sourceRepoPath;
    private JGitConfiguration config;
    private RepositoryCloner cloner;

    @BeforeEach
    void setUp() throws Exception {
        sourceRepoPath = tempDir.resolve("source-repo");
        Files.createDirectories(sourceRepoPath);
        try (Git git = Git.init().setDirectory(sourceRepoPath.toFile()).call()) {
            Files.writeString(sourceRepoPath.resolve("README.md"), "hello");
            git.add().addFilepattern(".").call();
            git.commit().setMessage("initial commit").setAuthor("test", "test@example.com").call();
        }

        config = new JGitConfiguration();
        config.setBaseClonePath(tempDir.resolve("clones").toString());
        cloner = new RepositoryCloner(config);
    }

    @AfterEach
    void tearDown() {
        if (config != null) {
            cloner.deleteRepository(config.getBaseClonePath());
        }
    }

    @Nested
    @DisplayName("Clone timeout wiring")
    class CloneTimeoutWiring {

        @Test
        @DisplayName("Clone succeeds when cloneTimeoutSeconds is set to a positive value")
        void positiveCloneTimeout_shouldStillCloneSuccessfully() {
            // Given
            config.setCloneTimeoutSeconds(30);

            // When
            String clonedPath = cloner.cloneRepository("file://" + sourceRepoPath, null);

            // Then
            assertThat(new File(clonedPath, ".git")).exists();
        }

        @Test
        @DisplayName("An unreachable remote fails fast instead of hanging indefinitely")
        void unreachableRemote_shouldFailWithinConfiguredTimeout() {
            // Given — a non-routable address (RFC 5737 TEST-NET) that will not answer,
            // combined with a short timeout so the test does not hang.
            config.setCloneTimeoutSeconds(2);
            String unreachableUrl = "https://192.0.2.1/unreachable-repo.git";

            // When / Then
            long startTime = System.currentTimeMillis();
            assertThatThrownBy(() -> cloner.cloneRepository(unreachableUrl, null))
                    .isInstanceOf(RepositoryCloneException.class);
            long elapsedMs = System.currentTimeMillis() - startTime;

            assertThat(elapsedMs).isLessThan(15_000);
        }
    }

    @Nested
    @DisplayName("Delete resilience")
    class DeleteResilience {

        @Test
        @DisplayName("Deleting an existing repository removes it from disk")
        void existingRepository_shouldBeRemoved() {
            // Given
            String clonedPath = cloner.cloneRepository("file://" + sourceRepoPath, null);
            assertThat(Paths.get(clonedPath)).exists();

            // When
            cloner.deleteRepository(clonedPath);

            // Then
            assertThat(Paths.get(clonedPath)).doesNotExist();
        }

        @Test
        @DisplayName("Deleting a non-existent path is a no-op and does not throw")
        void nonExistentPath_shouldNotThrow() {
            // Given
            String missingPath = tempDir.resolve("does-not-exist").toString();

            // When / Then
            cloner.deleteRepository(missingPath);
            cloner.deleteRepository(null);
        }
    }
}
