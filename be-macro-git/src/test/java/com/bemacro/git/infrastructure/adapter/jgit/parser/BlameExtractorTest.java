package com.bemacro.git.infrastructure.adapter.jgit.parser;

import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.constants.ChangeLineType;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.diff.Edit;
import org.eclipse.jgit.diff.EditList;
import org.eclipse.jgit.diff.RawTextComparator;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.patch.FileHeader;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.eclipse.jgit.util.io.DisabledOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that {@link BlameExtractor} correctly maps current line indices to
 * parent line indices using the {@link EditList}, so that
 * {@code previousState} for modified lines references the right parent line
 * (not just the same positional index).
 */
class BlameExtractorTest {

    @TempDir
    Path tempDir;

    private BlameExtractor blameExtractor;
    private Git git;
    private Repository repository;
    private Path repoPath;

    @BeforeEach
    void setUp() throws Exception {
        blameExtractor = new BlameExtractor();
        repoPath = tempDir.resolve("test-repo");
        Files.createDirectories(repoPath);
        git = Git.init().setDirectory(repoPath.toFile()).call();
        repository = git.getRepository();
    }

    @AfterEach
    void tearDown() {
        if (git != null) {
            git.close();
        }
    }

    // ==================== Helper Methods ====================

    private String commitFile(String filename, List<String> lines, String message,
                              String authorName, String authorEmail) throws Exception {
        Path filePath = repoPath.resolve(filename);
        Files.writeString(filePath, String.join("\n", lines) + "\n");
        git.add().addFilepattern(filename).call();
        RevCommit commit = git.commit()
                .setMessage(message)
                .setAuthor(authorName, authorEmail)
                .call();
        return commit.getName();
    }

    private String commitFile(String filename, List<String> lines, String message) throws Exception {
        return commitFile(filename, lines, message, "Alice", "alice@example.com");
    }

    private EditList computeEditList(String parentSha, String currentSha, String filePath) throws Exception {
        try (DiffFormatter diffFormatter = new DiffFormatter(DisabledOutputStream.INSTANCE);
             ObjectReader reader = repository.newObjectReader();
             RevWalk revWalk = new RevWalk(repository)) {

            diffFormatter.setRepository(repository);
            diffFormatter.setDiffComparator(RawTextComparator.DEFAULT);

            RevCommit parentCommit = revWalk.parseCommit(repository.resolve(parentSha));
            RevCommit currentCommit = revWalk.parseCommit(repository.resolve(currentSha));

            CanonicalTreeParser parentTree = new CanonicalTreeParser();
            parentTree.reset(reader, parentCommit.getTree());

            CanonicalTreeParser currentTree = new CanonicalTreeParser();
            currentTree.reset(reader, currentCommit.getTree());

            List<DiffEntry> diffs = diffFormatter.scan(parentTree, currentTree);

            for (DiffEntry diff : diffs) {
                String path = diff.getChangeType() == DiffEntry.ChangeType.DELETE
                        ? diff.getOldPath()
                        : diff.getNewPath();
                if (path.equals(filePath)) {
                    FileHeader header = diffFormatter.toFileHeader(diff);
                    return header.toEditList();
                }
            }
        }
        return new EditList();
    }

    private List<ChangedLine> extractChangedLines(String currentSha, String parentSha,
                                                   String filePath, EditList edits) {
        BlameResultCache cache = new BlameResultCache(100);
        return blameExtractor.extractChangedLines(
                git,
                repository,
                currentSha,
                parentSha,
                filePath,
                "MODIFY",
                edits,
                cache);
    }

    // ==================== mapCurrentToParent Unit Tests ====================

    @Nested
    @DisplayName("mapCurrentToParent line mapping")
    class MapCurrentToParent {

        @Test
        @DisplayName("Null or empty EditList falls back to same index")
        void nullOrEmptyEdits_shouldReturnSameIndex() {
            // Given
            EditList empty = new EditList();

            // When & Then
            assertThat(blameExtractor.mapCurrentToParent(5, null)).isEqualTo(5);
            assertThat(blameExtractor.mapCurrentToParent(5, empty)).isEqualTo(5);
        }

        @Test
        @DisplayName("Pure insertion at beginning: inserted lines map to -1, context lines shift")
        void pureInsertionAtBeginning_insertedLinesMapToMinusOne() {
            // Given — parent has 5 lines, insert 3 at beginning
            // Edit: INSERT beginA=0, endA=0, beginB=0, endB=3
            EditList edits = new EditList();
            edits.add(new Edit(0, 0, 0, 3));

            // When & Then — inserted lines have no parent
            assertThat(blameExtractor.mapCurrentToParent(0, edits)).isEqualTo(-1);
            assertThat(blameExtractor.mapCurrentToParent(1, edits)).isEqualTo(-1);
            assertThat(blameExtractor.mapCurrentToParent(2, edits)).isEqualTo(-1);

            // Context lines shift by -3 (3 lines inserted above them)
            assertThat(blameExtractor.mapCurrentToParent(3, edits)).isEqualTo(0);
            assertThat(blameExtractor.mapCurrentToParent(4, edits)).isEqualTo(1);
            assertThat(blameExtractor.mapCurrentToParent(6, edits)).isEqualTo(3);
        }

        @Test
        @DisplayName("Pure deletion at beginning: remaining lines shift forward in parent")
        void pureDeletionAtBeginning_remainingLinesShift() {
            // Given — delete 2 lines at beginning of parent
            // Edit: DELETE beginA=0, endA=2, beginB=0, endB=0
            EditList edits = new EditList();
            edits.add(new Edit(0, 2, 0, 0));

            // When & Then — current line 0 maps to parent line 2
            assertThat(blameExtractor.mapCurrentToParent(0, edits)).isEqualTo(2);
            assertThat(blameExtractor.mapCurrentToParent(1, edits)).isEqualTo(3);
            assertThat(blameExtractor.mapCurrentToParent(2, edits)).isEqualTo(4);
        }

        @Test
        @DisplayName("Pure replace: current line maps to corresponding parent line")
        void pureReplace_currentLineMapsToParent() {
            // Given — replace 1 line with 1 line at position 2
            // Edit: REPLACE beginA=2, endA=3, beginB=2, endB=3
            EditList edits = new EditList();
            edits.add(new Edit(2, 3, 2, 3));

            // When & Then
            assertThat(blameExtractor.mapCurrentToParent(2, edits)).isEqualTo(2);

            // Context lines (outside the edit) map directly since no shift
            assertThat(blameExtractor.mapCurrentToParent(0, edits)).isEqualTo(0);
            assertThat(blameExtractor.mapCurrentToParent(1, edits)).isEqualTo(1);
            assertThat(blameExtractor.mapCurrentToParent(3, edits)).isEqualTo(3);
        }

        @Test
        @DisplayName("Insert then modify: modified line maps to correct parent index")
        void insertThenModify_modifiedLineMapsCorrectly() {
            // Given — insert 2 lines at top, then modify line that was at parent index 2
            // Edit 1: INSERT beginA=0, endA=0, beginB=0, endB=2
            // Edit 2: REPLACE beginA=2, endA=3, beginB=4, endB=5
            EditList edits = new EditList();
            edits.add(new Edit(0, 0, 0, 2));
            edits.add(new Edit(2, 3, 4, 5));

            // When & Then — current line 4 maps to parent line 2 (NOT 4)
            assertThat(blameExtractor.mapCurrentToParent(4, edits)).isEqualTo(2);

            // Inserted lines
            assertThat(blameExtractor.mapCurrentToParent(0, edits)).isEqualTo(-1);
            assertThat(blameExtractor.mapCurrentToParent(1, edits)).isEqualTo(-1);

            // Context lines
            assertThat(blameExtractor.mapCurrentToParent(2, edits)).isEqualTo(0);
            assertThat(blameExtractor.mapCurrentToParent(3, edits)).isEqualTo(1);
        }

        @Test
        @DisplayName("Delete then modify: modified line maps to correct parent index")
        void deleteThenModify_modifiedLineMapsCorrectly() {
            // Given — delete 2 lines at top, then modify line that was at parent index 3
            // Edit 1: DELETE beginA=0, endA=2, beginB=0, endB=0
            // Edit 2: REPLACE beginA=3, endA=4, beginB=1, endB=2
            EditList edits = new EditList();
            edits.add(new Edit(0, 2, 0, 0));
            edits.add(new Edit(3, 4, 1, 2));

            // When & Then — current line 1 maps to parent line 3 (NOT 1)
            assertThat(blameExtractor.mapCurrentToParent(1, edits)).isEqualTo(3);

            // Context line — current line 0 maps to parent line 2
            assertThat(blameExtractor.mapCurrentToParent(0, edits)).isEqualTo(2);
        }

        @Test
        @DisplayName("Replace with more new lines than old: extra new lines map to -1")
        void replaceWithMoreNewThanOld_extraLinesMapToMinusOne() {
            // Given — replace 1 old line with 3 new lines
            // Edit: REPLACE beginA=0, endA=1, beginB=0, endB=3
            EditList edits = new EditList();
            edits.add(new Edit(0, 1, 0, 3));

            // When & Then — first new line maps to old line 0
            assertThat(blameExtractor.mapCurrentToParent(0, edits)).isEqualTo(0);

            // Extra new lines have no parent
            assertThat(blameExtractor.mapCurrentToParent(1, edits)).isEqualTo(-1);
            assertThat(blameExtractor.mapCurrentToParent(2, edits)).isEqualTo(-1);

            // Context after edit shifts: current 3 → parent 1 (offset = 1-3 = -2, so 3+(-2)=1)
            assertThat(blameExtractor.mapCurrentToParent(3, edits)).isEqualTo(1);
        }

        @Test
        @DisplayName("Multiple insertions: context lines between edits map correctly")
        void multipleInsertions_contextBetweenEditsMapsCorrectly() {
            // Given — insert 1 line at position 0, keep 2 lines, insert 1 line, keep rest
            // Edit 1: INSERT beginA=0, endA=0, beginB=0, endB=1
            // Edit 2: INSERT beginA=2, endA=2, beginB=3, endB=4
            EditList edits = new EditList();
            edits.add(new Edit(0, 0, 0, 1));
            edits.add(new Edit(2, 2, 3, 4));

            // When & Then
            assertThat(blameExtractor.mapCurrentToParent(0, edits)).isEqualTo(-1); // inserted
            assertThat(blameExtractor.mapCurrentToParent(1, edits)).isEqualTo(0);   // context, before edit 2
            assertThat(blameExtractor.mapCurrentToParent(2, edits)).isEqualTo(1);   // context, before edit 2
            assertThat(blameExtractor.mapCurrentToParent(3, edits)).isEqualTo(-1); // inserted
            assertThat(blameExtractor.mapCurrentToParent(4, edits)).isEqualTo(2);   // context after edit 2
            assertThat(blameExtractor.mapCurrentToParent(5, edits)).isEqualTo(3);   // context after edit 2
        }
    }

    // ==================== End-to-End Tests ====================

    @Nested
    @DisplayName("extractChangedLines end-to-end with real git repo")
    class ExtractChangedLines {

        @Test
        @DisplayName("Pure insertion: inserted lines have previousState=null and type=NEW")
        void pureInsertion_insertedLinesShouldHaveNullPreviousStateAndNewType() throws Exception {
            // Given — parent: 5 lines
            List<String> parentLines = List.of("lineA", "lineB", "lineC", "lineD", "lineE");
            String parentSha = commitFile("test.txt", parentLines, "parent commit", "Alice", "alice@example.com");

            // Current: 3 lines inserted at top
            List<String> currentLines = List.of("lineX", "lineY", "lineZ", "lineA", "lineB", "lineC", "lineD", "lineE");
            String currentSha = commitFile("test.txt", currentLines, "insert 3 lines", "Bob", "bob@example.com");

            EditList edits = computeEditList(parentSha, currentSha, "test.txt");

            // When
            List<ChangedLine> result = extractChangedLines(currentSha, parentSha, "test.txt", edits);

            // Then — only the 3 inserted lines should be attributed to current commit
            assertThat(result).hasSize(3);

            // All inserted lines should have null previousState and NEW type
            for (ChangedLine line : result) {
                assertThat(line.previousState()).isNull();
                assertThat(line.type()).isEqualTo(ChangeLineType.NEW);
                assertThat(line.currentState()).isNotNull();
            }

            // Verify line numbers (1-based)
            assertThat(result).extracting(ChangedLine::lineNumber)
                    .containsExactlyInAnyOrder(1, 2, 3);

            // Verify content of inserted lines
            assertThat(result).extracting(cl -> cl.currentState().content())
                    .containsExactlyInAnyOrder("lineX", "lineY", "lineZ");

            // Verify author of inserted lines is Bob
            assertThat(result).extracting(cl -> cl.currentState().authorEmail())
                    .containsOnly("bob@example.com");
        }

        @Test
        @DisplayName("Pure modification: modified line has previousState from parent's same line")
        void pureModification_modifiedLineHasPreviousStateFromParent() throws Exception {
            // Given — parent: 5 lines by Alice
            List<String> parentLines = List.of("lineA", "lineB", "lineC", "lineD", "lineE");
            String parentSha = commitFile("test.txt", parentLines, "parent commit", "Alice", "alice@example.com");

            // Current: only line 3 (index 2) changed
            List<String> currentLines = List.of("lineA", "lineB", "lineC-modified", "lineD", "lineE");
            String currentSha = commitFile("test.txt", currentLines, "modify line 3", "Bob", "bob@example.com");

            EditList edits = computeEditList(parentSha, currentSha, "test.txt");

            // When
            List<ChangedLine> result = extractChangedLines(currentSha, parentSha, "test.txt", edits);

            // Then — exactly 1 changed line
            assertThat(result).hasSize(1);
            ChangedLine changedLine = result.get(0);

            // Line number is 3 (1-based)
            assertThat(changedLine.lineNumber()).isEqualTo(3);

            // Type is MODIFIED
            assertThat(changedLine.type()).isEqualTo(ChangeLineType.MODIFIED);

            // Current state is from Bob
            assertThat(changedLine.currentState().content()).isEqualTo("lineC-modified");
            assertThat(changedLine.currentState().authorEmail()).isEqualTo("bob@example.com");

            // Previous state is from Alice — the original lineC
            assertThat(changedLine.previousState()).isNotNull();
            assertThat(changedLine.previousState().content()).isEqualTo("lineC");
            assertThat(changedLine.previousState().authorEmail()).isEqualTo("alice@example.com");
        }

        @Test
        @DisplayName("Insert then modify: previousState comes from parent's original line, not shifted index")
        void insertThenModify_previousStateFromCorrectParentLine() throws Exception {
            // Given — parent: 5 lines by Alice, lineC at index 2
            List<String> parentLines = List.of("lineA", "lineB", "lineC", "lineD", "lineE");
            String parentSha = commitFile("test.txt", parentLines, "parent commit", "Alice", "alice@example.com");

            // Current: insert 2 lines at top, modify lineC → lineC-modified (now at index 4)
            List<String> currentLines = List.of("lineX", "lineY", "lineA", "lineB", "lineC-modified", "lineD", "lineE");
            String currentSha = commitFile("test.txt", currentLines, "insert 2 + modify lineC", "Bob", "bob@example.com");

            EditList edits = computeEditList(parentSha, currentSha, "test.txt");

            // When
            List<ChangedLine> result = extractChangedLines(currentSha, parentSha, "test.txt", edits);

            // Then — should have 3 changed lines: 2 inserted + 1 modified
            assertThat(result).hasSize(3);

            // Find the modified line (line 5, 1-based, which is lineC-modified at index 4)
            ChangedLine modifiedLine = result.stream()
                    .filter(cl -> cl.type() == ChangeLineType.MODIFIED)
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Expected a MODIFIED line"));

            assertThat(modifiedLine.lineNumber()).isEqualTo(5);
            assertThat(modifiedLine.currentState().content()).isEqualTo("lineC-modified");
            assertThat(modifiedLine.currentState().authorEmail()).isEqualTo("bob@example.com");

            // The KEY assertion: previousState should be from parent's lineC (index 2), not lineE (index 4)
            assertThat(modifiedLine.previousState()).isNotNull();
            assertThat(modifiedLine.previousState().content()).isEqualTo("lineC");
            assertThat(modifiedLine.previousState().authorEmail()).isEqualTo("alice@example.com");

            // Verify the 2 inserted lines are NEW with null previousState
            List<ChangedLine> insertedLines = result.stream()
                    .filter(cl -> cl.type() == ChangeLineType.NEW)
                    .toList();
            assertThat(insertedLines).hasSize(2);
            for (ChangedLine inserted : insertedLines) {
                assertThat(inserted.previousState()).isNull();
            }
            assertThat(insertedLines).extracting(cl -> cl.currentState().content())
                    .containsExactlyInAnyOrder("lineX", "lineY");
        }

        @Test
        @DisplayName("Delete then modify: previousState comes from parent's original line, not shifted index")
        void deleteThenModify_previousStateFromCorrectParentLine() throws Exception {
            // Given — parent: 5 lines by Alice, lineD at index 3
            List<String> parentLines = List.of("lineA", "lineB", "lineC", "lineD", "lineE");
            String parentSha = commitFile("test.txt", parentLines, "parent commit", "Alice", "alice@example.com");

            // Current: delete lineA, lineB (indices 0-1), modify lineD → lineD-modified (now at index 1)
            List<String> currentLines = List.of("lineC", "lineD-modified", "lineE");
            String currentSha = commitFile("test.txt", currentLines, "delete 2 + modify lineD", "Bob", "bob@example.com");

            EditList edits = computeEditList(parentSha, currentSha, "test.txt");

            // When
            List<ChangedLine> result = extractChangedLines(currentSha, parentSha, "test.txt", edits);

            // Then — should have exactly 1 changed line: the modified lineD
            assertThat(result).hasSize(1);
            ChangedLine modifiedLine = result.get(0);

            // Line number is 2 (1-based, index 1 in current file)
            assertThat(modifiedLine.lineNumber()).isEqualTo(2);
            assertThat(modifiedLine.type()).isEqualTo(ChangeLineType.MODIFIED);
            assertThat(modifiedLine.currentState().content()).isEqualTo("lineD-modified");
            assertThat(modifiedLine.currentState().authorEmail()).isEqualTo("bob@example.com");

            // The KEY assertion: previousState should be from parent's lineD (index 3), NOT lineB (index 1)
            assertThat(modifiedLine.previousState()).isNotNull();
            assertThat(modifiedLine.previousState().content()).isEqualTo("lineD");
            assertThat(modifiedLine.previousState().authorEmail()).isEqualTo("alice@example.com");
        }

        @Test
        @DisplayName("Replace with more new lines: extra new lines are NEW, first maps to parent")
        void replaceWithMoreNewThanOld_extraLinesAreNew() throws Exception {
            // Given — parent: 3 lines
            List<String> parentLines = List.of("lineA", "lineB", "lineC");
            String parentSha = commitFile("test.txt", parentLines, "parent commit", "Alice", "alice@example.com");

            // Current: replace lineA with 3 new lines (lineA-mod, lineExtra1, lineExtra2)
            List<String> currentLines = List.of("lineA-mod", "lineExtra1", "lineExtra2", "lineB", "lineC");
            String currentSha = commitFile("test.txt", currentLines, "replace 1 with 3", "Bob", "bob@example.com");

            EditList edits = computeEditList(parentSha, currentSha, "test.txt");

            // When
            List<ChangedLine> result = extractChangedLines(currentSha, parentSha, "test.txt", edits);

            // Then — all 3 new lines are attributed to current commit
            assertThat(result).hasSize(3);

            // First line maps to parent's lineA (MODIFIED)
            ChangedLine firstLine = result.stream()
                    .filter(cl -> cl.lineNumber() == 1)
                    .findFirst()
                    .orElseThrow();
            assertThat(firstLine.type()).isEqualTo(ChangeLineType.MODIFIED);
            assertThat(firstLine.previousState()).isNotNull();
            assertThat(firstLine.previousState().content()).isEqualTo("lineA");
            assertThat(firstLine.currentState().content()).isEqualTo("lineA-mod");

            // Lines 2 and 3 are extra insertions (NEW)
            List<ChangedLine> newLines = result.stream()
                    .filter(cl -> cl.type() == ChangeLineType.NEW)
                    .toList();
            assertThat(newLines).hasSize(2);
            for (ChangedLine newLine : newLines) {
                assertThat(newLine.previousState()).isNull();
            }
        }

        @Test
        @DisplayName("Insertion in the middle: inserted lines are NEW, surrounding context unchanged")
        void insertionInTheMiddle_insertedLinesAreNew() throws Exception {
            // Given — parent: 5 lines
            List<String> parentLines = List.of("lineA", "lineB", "lineC", "lineD", "lineE");
            String parentSha = commitFile("test.txt", parentLines, "parent commit", "Alice", "alice@example.com");

            // Current: insert 2 lines after lineB (at index 2)
            List<String> currentLines = List.of("lineA", "lineB", "lineNew1", "lineNew2", "lineC", "lineD", "lineE");
            String currentSha = commitFile("test.txt", currentLines, "insert 2 in middle", "Bob", "bob@example.com");

            EditList edits = computeEditList(parentSha, currentSha, "test.txt");

            // When
            List<ChangedLine> result = extractChangedLines(currentSha, parentSha, "test.txt", edits);

            // Then — only the 2 inserted lines should be attributed to Bob
            assertThat(result).hasSize(2);

            for (ChangedLine line : result) {
                assertThat(line.type()).isEqualTo(ChangeLineType.NEW);
                assertThat(line.previousState()).isNull();
            }

            assertThat(result).extracting(ChangedLine::lineNumber)
                    .containsExactlyInAnyOrder(3, 4);
            assertThat(result).extracting(cl -> cl.currentState().content())
                    .containsExactlyInAnyOrder("lineNew1", "lineNew2");
        }

        @Test
        @DisplayName("Null EditList falls back to legacy same-index behavior")
        void nullEditList_fallsBackToSameIndex() throws Exception {
            // Given — parent: 5 lines, modify line 3 (index 2)
            List<String> parentLines = List.of("lineA", "lineB", "lineC", "lineD", "lineE");
            String parentSha = commitFile("test.txt", parentLines, "parent commit", "Alice", "alice@example.com");

            List<String> currentLines = List.of("lineA", "lineB", "lineC-modified", "lineD", "lineE");
            String currentSha = commitFile("test.txt", currentLines, "modify line 3", "Bob", "bob@example.com");

            // When — null edits (legacy behavior)
            List<ChangedLine> result = extractChangedLines(currentSha, parentSha, "test.txt", null);

            // Then — with null edits, mapCurrentToParent returns same index
            // For a pure replace with no shift, same index is correct
            assertThat(result).hasSize(1);
            ChangedLine line = result.get(0);
            assertThat(line.lineNumber()).isEqualTo(3);
            assertThat(line.type()).isEqualTo(ChangeLineType.MODIFIED);
            assertThat(line.previousState()).isNotNull();
            assertThat(line.previousState().content()).isEqualTo("lineC");
            assertThat(line.currentState().content()).isEqualTo("lineC-modified");
        }

        @Test
        @DisplayName("Insert then modify with null EditList: fallback produces different (buggy) result than correct edits")
        void insertThenModify_nullEdits_producesIncorrectPreviousState() throws Exception {
            // Given — parent: 5 lines, lineC at index 2
            List<String> parentLines = List.of("lineA", "lineB", "lineC", "lineD", "lineE");
            String parentSha = commitFile("test.txt", parentLines, "parent commit", "Alice", "alice@example.com");

            // Current: insert 2 lines at top, modify lineC (now at index 4)
            List<String> currentLines = List.of("lineX", "lineY", "lineA", "lineB", "lineC-modified", "lineD", "lineE");
            String currentSha = commitFile("test.txt", currentLines, "insert 2 + modify lineC", "Bob", "bob@example.com");

            // When — null edits (legacy buggy behavior)
            List<ChangedLine> buggyResult = extractChangedLines(currentSha, parentSha, "test.txt", null);

            // With null edits, mapCurrentToParent returns same index (4) → parent's lineE (the BUG)
            ChangedLine buggyModified = buggyResult.stream()
                    .filter(cl -> "lineC-modified".equals(cl.currentState().content()))
                    .findFirst()
                    .orElseThrow();

            assertThat(buggyModified.previousState().content()).isEqualTo("lineE");

            // With correct edits, mapCurrentToParent returns 2 → parent's lineC (the FIX)
            EditList edits = computeEditList(parentSha, currentSha, "test.txt");
            List<ChangedLine> fixedResult = extractChangedLines(currentSha, parentSha, "test.txt", edits);

            ChangedLine fixedModified = fixedResult.stream()
                    .filter(cl -> "lineC-modified".equals(cl.currentState().content()))
                    .findFirst()
                    .orElseThrow();

            assertThat(fixedModified.previousState().content()).isEqualTo("lineC");
        }
    }
}
