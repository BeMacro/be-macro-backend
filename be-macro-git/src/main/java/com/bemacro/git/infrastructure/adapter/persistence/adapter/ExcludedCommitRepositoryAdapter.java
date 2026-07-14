package com.bemacro.git.infrastructure.adapter.persistence.adapter;

import com.bemacro.git.application.port.output.ExcludedCommitRepositoryPort;
import com.bemacro.git.domain.entity.ExcludedCommit;
import com.bemacro.git.infrastructure.adapter.persistence.mapper.ExcludedCommitMapper;
import com.bemacro.git.infrastructure.adapter.persistence.repository.ExcludedCommitJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ExcludedCommitRepositoryAdapter implements ExcludedCommitRepositoryPort {

    private final ExcludedCommitJpaRepository jpaRepository;
    private final ExcludedCommitMapper mapper;

    @Override
    public ExcludedCommit save(ExcludedCommit exclusion) {
        return mapper.toDomain(jpaRepository.save(mapper.toJpaEntity(exclusion)));
    }

    @Override
    public List<ExcludedCommit> findByAnalysisId(UUID analysisId) {
        return jpaRepository.findByAnalysisId(analysisId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Set<String> findCommitShasByAnalysisId(UUID analysisId) {
        return jpaRepository.findCommitShasByAnalysisId(analysisId);
    }

    @Override
    public Optional<ExcludedCommit> findByAnalysisIdAndCommitSha(UUID analysisId, String commitSha) {
        return jpaRepository.findByAnalysisIdAndCommitSha(analysisId, commitSha)
                .map(mapper::toDomain);
    }

    @Override
    public boolean existsByAnalysisIdAndCommitSha(UUID analysisId, String commitSha) {
        return jpaRepository.existsByAnalysisIdAndCommitSha(analysisId, commitSha);
    }

    @Override
    public void deleteByAnalysisIdAndCommitSha(UUID analysisId, String commitSha) {
        jpaRepository.deleteByAnalysisIdAndCommitSha(analysisId, commitSha);
    }

    @Override
    public long countByAnalysisId(UUID analysisId) {
        return jpaRepository.countByAnalysisId(analysisId);
    }

    @Override
    public void deleteByAnalysisId(UUID analysisId) {
        jpaRepository.deleteByAnalysisId(analysisId);
    }
}
