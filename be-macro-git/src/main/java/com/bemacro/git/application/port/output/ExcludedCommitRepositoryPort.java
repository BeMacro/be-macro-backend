package com.bemacro.git.application.port.output;

import com.bemacro.git.domain.entity.ExcludedCommit;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ExcludedCommitRepositoryPort {

    ExcludedCommit save(ExcludedCommit exclusion);

    List<ExcludedCommit> findByAnalysisId(UUID analysisId);

    Set<String> findCommitShasByAnalysisId(UUID analysisId);

    Optional<ExcludedCommit> findByAnalysisIdAndCommitSha(UUID analysisId, String commitSha);

    boolean existsByAnalysisIdAndCommitSha(UUID analysisId, String commitSha);

    void deleteByAnalysisIdAndCommitSha(UUID analysisId, String commitSha);

    long countByAnalysisId(UUID analysisId);

    void deleteByAnalysisId(UUID analysisId);
}
