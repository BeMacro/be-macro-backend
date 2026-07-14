package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.exception.RepositoryCloneException;
import com.bemacro.git.infrastructure.config.JGitConfiguration;
import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepositorySessionTest {

    @Mock
    private RepositoryCloner repositoryCloner;

    @Mock
    private JGitConfiguration config;

    @InjectMocks
    private RepositorySession session;

    @TempDir
    Path tempDir;

    private String clonePath;

    private static final String REPO_URL = "https://github.com/user/repo.git";
    private static final String AUTH_TOKEN = "ghp_token";

    @BeforeEach
    void setUp() throws Exception {
        Path repoDir = tempDir.resolve("cloned-repo");
        Files.createDirectories(repoDir);
        try (Git ignored = Git.init().setDirectory(repoDir.toFile()).call()) {
        }
        clonePath = repoDir.toString();
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("Should return SessionHandle with correct path when clone succeeds")
        void cloneSuccess_shouldReturnSessionHandle() throws Exception {
            // Given
            when(repositoryCloner.cloneRepository(REPO_URL, AUTH_TOKEN)).thenReturn(clonePath);

            // When
            RepositorySession.SessionHandle handle = session.create(REPO_URL, AUTH_TOKEN);

            // Then
            assertThat(handle).isNotNull();
            assertThat(handle.path()).isEqualTo(clonePath);
            assertThat(handle.cloneDurationMs()).isNotNegative();
            assertThat(handle.repository()).isNotNull();
        }

        @Test
        @DisplayName("Should throw RepositoryCloneException when clone fails")
        void cloneFailure_shouldThrowRepositoryCloneException() {
            // Given
            when(repositoryCloner.cloneRepository(REPO_URL, AUTH_TOKEN))
                    .thenThrow(new RuntimeException("Connection refused"));

            // When / Then
            assertThatThrownBy(() -> session.create(REPO_URL, AUTH_TOKEN))
                    .isInstanceOf(RepositoryCloneException.class)
                    .hasMessageContaining(REPO_URL);
        }
    }

    @Nested
    @DisplayName("SessionHandle")
    class SessionHandleTests {

        @Test
        @DisplayName("close should invoke cleanup which deletes repository when cleanup is enabled")
        void close_withCleanupEnabled_shouldDeleteRepository() throws Exception {
            // Given
            when(repositoryCloner.cloneRepository(REPO_URL, AUTH_TOKEN)).thenReturn(clonePath);
            when(config.isCleanupAfterAnalysis()).thenReturn(true);
            RepositorySession.SessionHandle handle = session.create(REPO_URL, AUTH_TOKEN);

            // When
            handle.close();

            // Then
            verify(repositoryCloner).deleteRepository(clonePath);
        }

        @Test
        @DisplayName("close should not call deleteRepository when cleanup is disabled")
        void close_withCleanupDisabled_shouldNotDeleteRepository() throws Exception {
            // Given
            when(repositoryCloner.cloneRepository(REPO_URL, AUTH_TOKEN)).thenReturn(clonePath);
            when(config.isCleanupAfterAnalysis()).thenReturn(false);
            RepositorySession.SessionHandle handle = session.create(REPO_URL, AUTH_TOKEN);

            // When
            handle.close();

            // Then
            verify(repositoryCloner, never()).deleteRepository(anyString());
        }

        @Test
        @DisplayName("Should expose accessor values")
        void accessors_shouldReturnCorrectValues() throws Exception {
            // Given
            when(repositoryCloner.cloneRepository(REPO_URL, AUTH_TOKEN)).thenReturn(clonePath);

            // When
            RepositorySession.SessionHandle handle = session.create(REPO_URL, AUTH_TOKEN);

            // Then
            assertThat(handle.path()).isEqualTo(clonePath);
            assertThat(handle.cloneDurationMs()).isNotNegative();
            assertThat(handle.repository()).isNotNull();
            assertThat(handle.repository().getDirectory().toString())
                    .endsWith(".git");
        }
    }
}
