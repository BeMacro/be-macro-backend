package com.bemacro.git.infrastructure.adapter.jgit.parser;

import com.bemacro.git.domain.exception.BlameException;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.LineBlameState;
import com.bemacro.git.domain.valueobject.constants.ChangeLineType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.eclipse.jgit.api.BlameCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.blame.BlameResult;
import org.eclipse.jgit.diff.Edit;
import org.eclipse.jgit.diff.EditList;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.PersonIdent;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Extracts blame information and changed lines from Git commits.
 * Performs blame analysis and compares current vs previous states.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class BlameExtractor {
    
    private static final String CHANGE_TYPE_ADD = "ADD";
    private static final String CHANGE_TYPE_DELETE = "DELETE";

    /**
     * Extracts changed lines with previous state comparison.
     *
     * @param git Git instance (managed by caller)
     * @param repository Repository instance (managed by caller)
     * @param currentCommitSha current commit SHA
     * @param parentCommitSha parent commit SHA
     * @param filePath file path to analyze
     * @param changeType the type of change (ADD, DELETE, MODIFY)
     * @param edits line-level diff edits between parent and current (nullable; used for MODIFY to map current→parent line indices)
     * @param blameCache session-scoped blame result cache
     * @return list of changed lines with blame data
     */
    public List<ChangedLine> extractChangedLines(Git git,
                                                   Repository repository,
                                                   String currentCommitSha,
                                                   String parentCommitSha,
                                                   String filePath,
                                                   String changeType,
                                                   EditList edits,
                                                   BlameResultCache blameCache) {
        if (CHANGE_TYPE_ADD.equals(changeType)) {
            return extractAddedFileLines(git, repository, currentCommitSha, filePath, blameCache);
        }

        if (CHANGE_TYPE_DELETE.equals(changeType)) {
            return extractDeletedFileLines(git, repository, parentCommitSha, filePath, blameCache);
        }

        return extractModifiedFileLines(git, repository, currentCommitSha, parentCommitSha, filePath, edits, blameCache);
    }

    /**
     * Extracts all lines from a newly added file.
     */
    private List<ChangedLine> extractAddedFileLines(Git git,
                                                     Repository repository,
                                                     String commitSha,
                                                     String filePath,
                                                     BlameResultCache blameCache) {
        List<ChangedLine> changedLines = new ArrayList<>();
        
        BlameResult blameResult = performBlame(git, repository, commitSha, filePath, blameCache);
        if (Objects.isNull(blameResult) || Objects.isNull(blameResult.getResultContents())) {
            throw new BlameException("Blame failed for added file: " + filePath);
        }
        
        int lineCount = blameResult.getResultContents().size();
        for (int i = 0; i < lineCount; i++) {
            RevCommit sourceCommit = blameResult.getSourceCommit(i);
            LineBlameState currentState = buildBlameState(blameResult, sourceCommit, i);
            
            changedLines.add(ChangedLine.builder()
                    .lineNumber(i + 1)
                    .previousState(null)
                    .currentState(currentState)
                    .build());
        }
        
        log.debug("Extracted {} lines from added file: {}", changedLines.size(), filePath);
        return changedLines;
    }
    
    /**
     * Extracts all lines from a deleted file.
     */
    private List<ChangedLine> extractDeletedFileLines(Git git,
                                                       Repository repository,
                                                       String parentCommitSha,
                                                       String filePath,
                                                       BlameResultCache blameCache) {
        List<ChangedLine> changedLines = new ArrayList<>();
        
        if (Objects.isNull(parentCommitSha)) {
            throw new BlameException("No parent commit for deleted file: " + filePath);
        }
        
        BlameResult blameResult = performBlame(git, repository, parentCommitSha, filePath, blameCache);
        if (Objects.isNull(blameResult) || Objects.isNull(blameResult.getResultContents())) {
            throw new BlameException("Blame failed for deleted file: " + filePath);
        }
        
        int lineCount = blameResult.getResultContents().size();
        for (int i = 0; i < lineCount; i++) {
            RevCommit sourceCommit = blameResult.getSourceCommit(i);
            LineBlameState previousState = buildBlameState(blameResult, sourceCommit, i);
            
            changedLines.add(ChangedLine.builder()
                    .lineNumber(i + 1)
                    .previousState(previousState)
                    .currentState(null)
                    .build());
        }
        
        log.debug("Extracted {} lines from deleted file: {}", changedLines.size(), filePath);
        return changedLines;
    }

    /**
     * Extracts modified lines by comparing current and parent blame.
     * Uses the {@link EditList} to correctly map current line indices to
     * parent line indices, accounting for insertions and deletions that
     * shift line positions between the two versions.
     */
    private List<ChangedLine> extractModifiedFileLines(Git git,
                                                        Repository repository,
                                                        String currentCommitSha,
                                                        String parentCommitSha,
                                                        String filePath,
                                                        EditList edits,
                                                        BlameResultCache blameCache) {
        List<ChangedLine> changedLines = new ArrayList<>();

        BlameResult currentBlame = performBlame(git, repository, currentCommitSha, filePath, blameCache);
        if (Objects.isNull(currentBlame) || Objects.isNull(currentBlame.getResultContents())) {
            throw new BlameException("Blame failed for file: " + filePath);
        }

        BlameResult parentBlame = null;
        if (Objects.nonNull(parentCommitSha)) {
            parentBlame = performBlame(git, repository, parentCommitSha, filePath, blameCache);
        }

        int currentLineCount = currentBlame.getResultContents().size();

        for (int i = 0; i < currentLineCount; i++) {
            RevCommit sourceCommit = currentBlame.getSourceCommit(i);

            if (!sourceCommit.getName().equals(currentCommitSha)) {
                continue;
            }

            LineBlameState currentState = buildBlameState(currentBlame, sourceCommit, i);
            int parentIndex = mapCurrentToParent(i, edits);
            LineBlameState previousState = parentIndex < 0
                    ? null
                    : buildPreviousState(parentBlame, parentIndex);

            ChangeLineType lineType = parentIndex < 0
                    ? ChangeLineType.NEW
                    : ChangeLineType.MODIFIED;

            changedLines.add(ChangedLine.builder()
                    .lineNumber(i + 1)
                    .previousState(previousState)
                    .currentState(currentState)
                    .type(lineType)
                    .build());
        }

        log.debug("Extracted {} changed lines from modified file: {}", changedLines.size(), filePath);
        return changedLines;
    }

    /**
     * Maps a current (new) line index to the corresponding parent (old) line
     * index using the {@link EditList} from the file diff.
     *
     * <p>The EditList describes insertions, deletions, and replacements between
     * the parent and current version of a file. For each current line, this
     * method determines which parent line it corresponds to:
     * <ul>
     *   <li>Lines inside a REPLACE edit: mapped to the corresponding parent
     *       line (beginA + k), or -1 if the line is an extra insertion within
     *       the replace (more new lines than old lines)</li>
     *   <li>Lines inside an INSERT edit: no parent line (-1)</li>
     *   <li>Lines outside any edit: mapped via an accumulated offset that
     *       accounts for all edits above the current position</li>
     * </ul>
     *
     * <p>If {@code edits} is null or empty, returns {@code currentLineIndex}
     * unchanged (legacy same-index behavior). This preserves backward
     * compatibility when the caller cannot supply an EditList.
     *
     * @param currentLineIndex 0-based line index in the current file
     * @param edits            the EditList from the file diff; if null,
     *                         returns currentLineIndex (legacy behavior)
     * @return the 0-based parent line index, or -1 if the line has no parent
     *         (was inserted, not a modification of an existing line)
     */
    int mapCurrentToParent(int currentLineIndex, EditList edits) {
        if (CollectionUtils.isEmpty(edits)) {
            return currentLineIndex;
        }

        int offset = 0;

        for (Edit edit : edits) {
            int beginB = edit.getBeginB();
            int endB = edit.getEndB();
            int beginA = edit.getBeginA();
            int endA = edit.getEndA();

            if (currentLineIndex < beginB) {
                return currentLineIndex + offset;
            }

            if (currentLineIndex >= beginB && currentLineIndex < endB) {
                Edit.Type type = edit.getType();
                if (type == Edit.Type.REPLACE) {
                    int k = currentLineIndex - beginB;
                    int parentLines = endA - beginA;
                    if (k < parentLines) {
                        return beginA + k;
                    }
                    return -1;
                }
                return -1;
            }

            offset += (endA - beginA) - (endB - beginB);
        }

        return currentLineIndex + offset;
    }

    /**
     * Performs Git blame on a file.
     */
    private BlameResult performBlame(Git git,
                                     Repository repository,
                                     String commitSha,
                                     String filePath,
                                     BlameResultCache blameCache) {
        BlameResult cached = blameCache.get(commitSha, filePath);
        if (cached != null) {
            return cached;
        }

        try {
            ObjectId commitId = repository.resolve(commitSha);
            if (Objects.isNull(commitId)) {
                log.warn("Commit not found: {}", commitSha);
                return null;
            }

            BlameCommand blameCommand = git.blame()
                    .setFilePath(filePath)
                    .setStartCommit(commitId);
            
            BlameResult result = blameCommand.call();
            blameCache.put(commitSha, filePath, result);
            return result;

        } catch (IOException | GitAPIException e) {
            log.error("Blame failed: file={}, commit={}", filePath, commitSha, e);
            throw new BlameException("Blame operation failed: " + filePath, e);
        }
    }

    /**
     * Builds blame state from blame result.
     */
    private LineBlameState buildBlameState(BlameResult blameResult, 
                                           RevCommit commit, 
                                           int lineIndex) {
        String content = blameResult.getResultContents().getString(lineIndex);
        content = sanitizeContent(content);
        PersonIdent author = commit.getAuthorIdent();
        
        return new LineBlameState(
            content,
            author.getEmailAddress(),
            commit.getName(),
            Instant.ofEpochSecond(commit.getCommitTime())
        );
    }

    /**
     * Builds blame state from parent commit.
     */
    private LineBlameState buildPreviousState(BlameResult parentBlame, int lineIndex) {
        if (Objects.isNull(parentBlame) || Objects.isNull(parentBlame.getResultContents())) {
            return null;
        }
        
        int parentLineCount = parentBlame.getResultContents().size();
        if (lineIndex >= parentLineCount) {
            return null;
        }
        
        RevCommit parentCommit = parentBlame.getSourceCommit(lineIndex);
        return buildBlameState(parentBlame, parentCommit, lineIndex);
    }

    /**
     * Sanitizes content for PostgreSQL storage.
     */
    private String sanitizeContent(String content) {
        if (Objects.isNull(content)) {
            return "";
        }
        // Remove null bytes and control characters
        return content.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "");
    }
}
