package com.bemacro.git.domain.port.output;

import com.bemacro.git.domain.entity.Commit;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for commit persistence operations.
 *
 * @author Ömer Karabaş
 */
public interface CommitRepository {

    /**
     * Saves a commit.
     */
    Commit save(Commit commit);
    
    /**
     * Saves multiple commits.
     */
    List<Commit> saveAll(List<Commit> commits);
    
    /**
     * Finds a commit by SHA.
     */
    Optional<Commit> findBySha(String sha);
    
    /**
     * Finds all commits for a datasource.
     */
    List<Commit> findByDatasourceId(UUID datasourceId);
    
    /**
     * Checks if a commit exists.
     */
    boolean existsBySha(String sha);
    
    /**
     * Deletes a commit by SHA.
     */
    void deleteBySha(String sha);
    
    /**
     * Deletes all commits for a datasource.
     */
    void deleteByDatasourceId(UUID datasourceId);
}
