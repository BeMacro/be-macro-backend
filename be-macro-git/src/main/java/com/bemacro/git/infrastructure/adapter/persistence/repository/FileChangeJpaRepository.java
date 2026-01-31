package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.FileChangeJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for file changes.
 *
 * @author Ömer Karabaş
 */
@Repository
public interface FileChangeJpaRepository extends JpaRepository<FileChangeJpaEntity, UUID> {

    List<FileChangeJpaEntity> findByCommitSha(String commitSha);

    List<FileChangeJpaEntity> findByCommitShaIn(java.util.Collection<String> commitShas);

    void deleteByCommitSha(String commitSha);

    @Modifying
    @Query("DELETE FROM FileChangeJpaEntity fc WHERE fc.commitSha IN (SELECT c.sha FROM CommitJpaEntity c WHERE c.developmentAnalysisId = :developmentAnalysisId)")
    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);

    @Modifying
    @Query("DELETE FROM FileChangeJpaEntity fc WHERE fc.commitSha IN (SELECT c.sha FROM CommitJpaEntity c WHERE c.developmentAnalysisId = :developmentAnalysisId AND c.repositoryFullName = :repositoryFullName)")
    void deleteByDevelopmentAnalysisIdAndRepositoryFullName(UUID developmentAnalysisId, String repositoryFullName);
}
