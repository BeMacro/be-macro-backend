package com.bemacro.git.domain.port.output;

import com.bemacro.git.domain.entity.FileChange;

import java.util.List;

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
     * Finds all file changes for a commit.
     */
    List<FileChange> findByCommitSha(String commitSha);
    
    /**
     * Deletes all file changes for a commit.
     */
    void deleteByCommitSha(String commitSha);
}
