package com.bemacro.git.application.service;

import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.git.application.port.output.ExcludedCommitRepositoryPort;
import com.bemacro.git.domain.entity.ExcludedCommit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Service for managing excluded commits per analysis.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExcludedCommitService {

    private final ExcludedCommitRepositoryPort excludedCommitRepository;

    /**
     * Exclude a commit from an analysis.
     */
    @Transactional
    public ExcludedCommit excludeCommit(UUID analysisId, String commitSha, String excludedBy, String reason) {
        log.info("Excluding commit {} from analysis {}", commitSha, analysisId);

        // Check if already excluded
        Optional<ExcludedCommit> existing = excludedCommitRepository
                .findByAnalysisIdAndCommitSha(analysisId, commitSha);
        
        if (existing.isPresent()) {
            log.debug("Commit {} is already excluded from analysis {}", commitSha, analysisId);
            return existing.orElseThrow(() -> new ResourceNotFoundException("ExcludedCommit", commitSha));
        }

        ExcludedCommit exclusion = ExcludedCommit.builder()
                .analysisId(analysisId)
                .commitSha(commitSha)
                .excludedAt(Instant.now())
                .excludedBy(excludedBy)
                .reason(reason)
                .build();

        return excludedCommitRepository.save(exclusion);
    }

    /**
     * Re-include a previously excluded commit.
     */
    @Transactional
    public void includeCommit(UUID analysisId, String commitSha) {
        log.info("Re-including commit {} in analysis {}", commitSha, analysisId);
        excludedCommitRepository.deleteByAnalysisIdAndCommitSha(analysisId, commitSha);
    }

    /**
     * Get all excluded commits for an analysis.
     */
    @Transactional(readOnly = true)
    public List<ExcludedCommit> getExcludedCommits(UUID analysisId) {
        return excludedCommitRepository.findByAnalysisId(analysisId);
    }

    /**
     * Get the set of excluded commit SHAs for filtering.
     */
    @Transactional(readOnly = true)
    public Set<String> getExcludedCommitShas(UUID analysisId) {
        return excludedCommitRepository.findCommitShasByAnalysisId(analysisId);
    }

    /**
     * Check if a commit is excluded.
     */
    @Transactional(readOnly = true)
    public boolean isCommitExcluded(UUID analysisId, String commitSha) {
        return excludedCommitRepository.existsByAnalysisIdAndCommitSha(analysisId, commitSha);
    }

    /**
     * Count excluded commits for an analysis.
     */
    @Transactional(readOnly = true)
    public long countExcludedCommits(UUID analysisId) {
        return excludedCommitRepository.countByAnalysisId(analysisId);
    }
}
