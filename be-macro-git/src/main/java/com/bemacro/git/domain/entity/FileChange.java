package com.bemacro.git.domain.entity;

import com.bemacro.git.domain.valueobject.ChangedLine;
import com.bemacro.git.domain.valueobject.constants.ChangeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Domain entity representing a file change within a commit.
 * Contains the file path, change type, and line-level changes with blame data.
 *
 * @author Ömer Karabaş
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileChange {

    private UUID id;
    
    private String commitSha;
    
    private String filePath;
    
    private ChangeType changeType;
    
    /**
     * Old file path for RENAME operations.
     */
    private String oldFilePath;
    
    /**
     * Line-level changes with blame information.
     * Stored as JSONB in database.
     */
    @Builder.Default
    private List<ChangedLine> changedLines = new ArrayList<>();
    
    // ============ RUNTIME CALCULATIONS ============
    // No pre-computed aggregates stored!
    
    /**
     * Counts new lines (no previous state).
     */
    public int countNewLines() {
        return (int) changedLines.stream()
                .filter(l -> l.previousState() == null)
                .count();
    }
    
    /**
     * Counts deleted lines (no current state).
     */
    public int countDeletedLines() {
        return (int) changedLines.stream()
                .filter(l -> l.currentState() == null)
                .count();
    }
    
    /**
     * Counts modified lines (both states exist).
     */
    public int countModifiedLines() {
        return (int) changedLines.stream()
                .filter(l -> l.previousState() != null && l.currentState() != null)
                .count();
    }
    
    /**
     * Returns total line changes.
     */
    public int totalChanges() {
        return changedLines.size();
    }
}
