package com.bemacro.git.domain.port.output;

import com.bemacro.git.domain.entity.FileChange;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for file change persistence operations.
 *
 * @author Ömer Karabaş
 */
public interface FileChangeRepository {

    /**
     * Saves a file change.
     */
    FileChange save(FileChange fileChange);
    
    /**
     * Saves multiple file changes.
     */
    List<FileChange> saveAll(List<FileChange> fileChanges);
    
    /**
     * Finds a file change by ID.
     */
    Optional<FileChange> findById(UUID id);
    
    /**
     * Finds all file changes for a commit.
     */
    List<FileChange> findByCommitSha(String commitSha);
    
    /**
     * Deletes all file changes for a commit.
     */
    void deleteByCommitSha(String commitSha);
}
