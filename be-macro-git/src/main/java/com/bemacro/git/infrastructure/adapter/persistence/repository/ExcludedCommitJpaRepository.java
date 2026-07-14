package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.ExcludedCommitJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ExcludedCommitJpaRepository extends JpaRepository<ExcludedCommitJpaEntity, Long> {

    List<ExcludedCommitJpaEntity> findByAnalysisId(UUID analysisId);

    @Query("SELECT e.commitSha FROM ExcludedCommitJpaEntity e WHERE e.analysisId = :analysisId")
    Set<String> findCommitShasByAnalysisId(UUID analysisId);

    Optional<ExcludedCommitJpaEntity> findByAnalysisIdAndCommitSha(UUID analysisId, String commitSha);

    boolean existsByAnalysisIdAndCommitSha(UUID analysisId, String commitSha);

    void deleteByAnalysisIdAndCommitSha(UUID analysisId, String commitSha);

    long countByAnalysisId(UUID analysisId);

    void deleteByAnalysisId(UUID analysisId);
}
