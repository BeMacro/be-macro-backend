package com.bemacro.git.infrastructure.adapter.jgit;

import com.bemacro.git.domain.valueobject.constants.ChangeType;
import com.bemacro.git.infrastructure.adapter.jgit.parser.BlameExtractor;
import com.bemacro.git.infrastructure.config.JGitConfiguration;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.revwalk.RevCommit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommitAnalyzerUtilTest {

    @Mock
    private BlameExtractor blameExtractor;

    @Mock
    private JGitConfiguration jGitConfiguration;

    @InjectMocks
    private CommitAnalyzer commitAnalyzer;

    @Nested
    @DisplayName("sanitizeRepoUrl")
    class SanitizeRepoUrl {

        @Test
        @DisplayName("should remove .git suffix from URL")
        void withGitSuffix_shouldRemoveSuffix() {
            String url = "https://github.com/owner/repo.git";
            String result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "sanitizeRepoUrl", (Object) url);
            assertThat(result).isEqualTo("https://github.com/owner/repo");
        }

        @Test
        @DisplayName("should return URL unchanged when no .git suffix")
        void withoutGitSuffix_shouldReturnUnchanged() {
            String url = "https://github.com/owner/repo";
            String result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "sanitizeRepoUrl", (Object) url);
            assertThat(result).isEqualTo("https://github.com/owner/repo");
        }

        @Test
        @DisplayName("should return null for null input")
        void nullInput_shouldReturnNull() {
            String result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "sanitizeRepoUrl", (Object) null);
            assertThat(result).isNull();
        }
    }

    @Nested
    @DisplayName("detectRevert")
    class DetectRevert {

        @Test
        @DisplayName("should return true when message starts with 'Revert '")
        void revertPrefixWithSpace_shouldReturnTrue() {
            RevCommit commit = mock(RevCommit.class);
            when(commit.getFullMessage()).thenReturn("Revert fix for issue #123");
            boolean result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "detectRevert", commit);
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("should return true when message starts with 'revert ' (case insensitive)")
        void revertLowercase_shouldReturnTrue() {
            RevCommit commit = mock(RevCommit.class);
            when(commit.getFullMessage()).thenReturn("revert previous commit");
            boolean result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "detectRevert", commit);
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("should return false when message starts with 'Revert:' (colon instead of space)")
        void revertWithColon_shouldReturnFalse() {
            RevCommit commit = mock(RevCommit.class);
            when(commit.getFullMessage()).thenReturn("Revert: fix for issue #123");
            boolean result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "detectRevert", commit);
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("should return false for non-revert message")
        void nonRevertMessage_shouldReturnFalse() {
            RevCommit commit = mock(RevCommit.class);
            when(commit.getFullMessage()).thenReturn("Fix bug in login flow");
            boolean result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "detectRevert", commit);
            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("should return false when message is null")
        void nullMessage_shouldReturnFalse() {
            RevCommit commit = mock(RevCommit.class);
            when(commit.getFullMessage()).thenReturn(null);
            boolean result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "detectRevert", commit);
            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("mapChangeType")
    class MapChangeType {

        @Test
        @DisplayName("should map ADD to ChangeType.ADD")
        void add_shouldMapToAdd() {
            ChangeType result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "mapChangeType", DiffEntry.ChangeType.ADD);
            assertThat(result).isEqualTo(ChangeType.ADD);
        }

        @Test
        @DisplayName("should map MODIFY to ChangeType.MODIFY")
        void modify_shouldMapToModify() {
            ChangeType result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "mapChangeType", DiffEntry.ChangeType.MODIFY);
            assertThat(result).isEqualTo(ChangeType.MODIFY);
        }

        @Test
        @DisplayName("should map DELETE to ChangeType.DELETE")
        void delete_shouldMapToDelete() {
            ChangeType result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "mapChangeType", DiffEntry.ChangeType.DELETE);
            assertThat(result).isEqualTo(ChangeType.DELETE);
        }

        @Test
        @DisplayName("should map RENAME to ChangeType.RENAME")
        void rename_shouldMapToRename() {
            ChangeType result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "mapChangeType", DiffEntry.ChangeType.RENAME);
            assertThat(result).isEqualTo(ChangeType.RENAME);
        }

        @Test
        @DisplayName("should map COPY to ChangeType.COPY")
        void copy_shouldMapToCopy() {
            ChangeType result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "mapChangeType", DiffEntry.ChangeType.COPY);
            assertThat(result).isEqualTo(ChangeType.COPY);
        }
    }

    @Nested
    @DisplayName("getRelevantFilePath")
    class GetRelevantFilePath {

        @Test
        @DisplayName("should return oldPath for DELETE change type")
        void delete_shouldReturnOldPath() {
            DiffEntry diff = mock(DiffEntry.class);
            when(diff.getChangeType()).thenReturn(DiffEntry.ChangeType.DELETE);
            when(diff.getOldPath()).thenReturn("old/path/file.java");
            String result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "getRelevantFilePath", diff);
            assertThat(result).isEqualTo("old/path/file.java");
        }

        @Test
        @DisplayName("should return newPath for ADD change type")
        void add_shouldReturnNewPath() {
            DiffEntry diff = mock(DiffEntry.class);
            when(diff.getChangeType()).thenReturn(DiffEntry.ChangeType.ADD);
            when(diff.getNewPath()).thenReturn("new/path/file.java");
            String result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "getRelevantFilePath", diff);
            assertThat(result).isEqualTo("new/path/file.java");
        }

        @Test
        @DisplayName("should return newPath for MODIFY change type")
        void modify_shouldReturnNewPath() {
            DiffEntry diff = mock(DiffEntry.class);
            when(diff.getChangeType()).thenReturn(DiffEntry.ChangeType.MODIFY);
            when(diff.getNewPath()).thenReturn("new/path/file.java");
            String result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "getRelevantFilePath", diff);
            assertThat(result).isEqualTo("new/path/file.java");
        }

        @Test
        @DisplayName("should return newPath for RENAME change type")
        void rename_shouldReturnNewPath() {
            DiffEntry diff = mock(DiffEntry.class);
            when(diff.getChangeType()).thenReturn(DiffEntry.ChangeType.RENAME);
            when(diff.getNewPath()).thenReturn("new/path/file.java");
            String result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "getRelevantFilePath", diff);
            assertThat(result).isEqualTo("new/path/file.java");
        }

        @Test
        @DisplayName("should return newPath for COPY change type")
        void copy_shouldReturnNewPath() {
            DiffEntry diff = mock(DiffEntry.class);
            when(diff.getChangeType()).thenReturn(DiffEntry.ChangeType.COPY);
            when(diff.getNewPath()).thenReturn("new/path/file.java");
            String result = ReflectionTestUtils.invokeMethod(commitAnalyzer, "getRelevantFilePath", diff);
            assertThat(result).isEqualTo("new/path/file.java");
        }
    }
}
