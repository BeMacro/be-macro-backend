package com.bemacro.git.infrastructure.adapter.jgit.parser;

import com.bemacro.git.domain.exception.BlameException;
import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.LineBlameState;
import com.bemacro.git.domain.valueobject.constants.ChangeLineType;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.BlameCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.blame.BlameResult;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.PersonIdent;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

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
     * @return list of changed lines with blame data
     */
    public List<ChangedLine> extractChangedLines(Git git,
                                                  Repository repository,
                                                  String currentCommitSha,
                                                  String parentCommitSha,
                                                  String filePath,
                                                  String changeType) {
        // Handle ADD: all lines are new
        if (CHANGE_TYPE_ADD.equals(changeType)) {
            return extractAddedFileLines(git, repository, currentCommitSha, filePath);
        }
        
        // Handle DELETE: all lines are removed
        if (CHANGE_TYPE_DELETE.equals(changeType)) {
            return extractDeletedFileLines(git, repository, parentCommitSha, filePath);
        }
        
        // Handle MODIFY: standard blame comparison
        return extractModifiedFileLines(git, repository, currentCommitSha, parentCommitSha, filePath);
    }

    /**
     * Extracts all lines from a newly added file.
     */
    private List<ChangedLine> extractAddedFileLines(Git git,
                                                     Repository repository,
                                                     String commitSha,
                                                     String filePath) {
        List<ChangedLine> changedLines = new ArrayList<>();
        
        BlameResult blameResult = performBlame(git, repository, commitSha, filePath);
        if (blameResult == null || blameResult.getResultContents() == null) {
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
                                                       String filePath) {
        List<ChangedLine> changedLines = new ArrayList<>();
        
        if (parentCommitSha == null) {
            throw new BlameException("No parent commit for deleted file: " + filePath);
        }
        
        BlameResult blameResult = performBlame(git, repository, parentCommitSha, filePath);
        if (blameResult == null || blameResult.getResultContents() == null) {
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
     */
    private List<ChangedLine> extractModifiedFileLines(Git git,
                                                        Repository repository,
                                                        String currentCommitSha,
                                                        String parentCommitSha,
                                                        String filePath) {
        List<ChangedLine> changedLines = new ArrayList<>();
        
        BlameResult currentBlame = performBlame(git, repository, currentCommitSha, filePath);
        if (currentBlame == null || currentBlame.getResultContents() == null) {
            throw new BlameException("Blame failed for file: " + filePath);
        }

        BlameResult parentBlame = null;
        if (parentCommitSha != null) {
            parentBlame = performBlame(git, repository, parentCommitSha, filePath);
        }

        int currentLineCount = currentBlame.getResultContents().size();
        
        for (int i = 0; i < currentLineCount; i++) {
            RevCommit sourceCommit = currentBlame.getSourceCommit(i);
            
            // Only lines modified in current commit
            if (!sourceCommit.getName().equals(currentCommitSha)) {
                continue;
            }
            
            LineBlameState currentState = buildBlameState(currentBlame, sourceCommit, i);
            LineBlameState previousState = buildPreviousState(parentBlame, i);

            // Explicit MODIFIED: this line was changed in current commit (file diff was MODIFY).
            // If previousState is null (e.g. parent blame missing), type would default to NEW and we'd lose refactor.
            changedLines.add(ChangedLine.builder()
                    .lineNumber(i + 1)
                    .previousState(previousState)
                    .currentState(currentState)
                    .type(ChangeLineType.MODIFIED)
                    .build());
        }

        log.debug("Extracted {} changed lines from modified file: {}", changedLines.size(), filePath);
        return changedLines;
    }

    /**
     * Performs Git blame on a file.
     */
    private BlameResult performBlame(Git git,
                                     Repository repository,
                                     String commitSha,
                                     String filePath) {
        try {
            ObjectId commitId = repository.resolve(commitSha);
            if (commitId == null) {
                log.warn("Commit not found: {}", commitSha);
                return null;
            }

            BlameCommand blameCommand = git.blame()
                    .setFilePath(filePath)
                    .setStartCommit(commitId);
            
            return blameCommand.call();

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
        if (parentBlame == null || parentBlame.getResultContents() == null) {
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
        if (content == null) {
            return "";
        }
        // Remove null bytes and control characters
        return content.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "");
    }
}
