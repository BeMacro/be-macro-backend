package com.bemacro.git.application.service;

import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for retrieving raw data (commits, PRs) for a development analysis.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisDataService {

    private final DevelopmentAnalysisService developmentAnalysisService;
    private final CommitRepository commitRepository;
    private final PullRequestRepository pullRequestRepository;

    @Transactional(readOnly = true)
    public List<Commit> getCommits(UUID analysisId) {
        DevelopmentAnalysis analysis = developmentAnalysisService.getById(analysisId);

        // TODO: Add pagination support in repository and here
        List<Commit> allCommits = commitRepository.findByDatasourceId(analysis.getDatasourceId());

        // Filter by repository if specific repo is selected
        if (analysis.getRepositoryFullName() != null && !analysis.getRepositoryFullName().equals("*")) {
            return allCommits.stream()
                    .filter(c -> analysis.getRepositoryFullName().equals(c.getRepositoryFullName()))
                    .collect(Collectors.toList());
        }

        return allCommits;
    }

    @Transactional(readOnly = true)
    public List<PullRequest> getPullRequests(UUID analysisId) {
        DevelopmentAnalysis analysis = developmentAnalysisService.getById(analysisId);

        // TODO: Add pagination support in repository and here
        List<PullRequest> allPrs = pullRequestRepository.findByDatasourceId(analysis.getDatasourceId());

        // Filter by repository
        if (analysis.getRepositoryFullName() != null && !analysis.getRepositoryFullName().equals("*")) {
            return allPrs.stream()
                    .filter(pr -> pr.getTargetRepoFullName() != null &&
                            pr.getTargetRepoFullName().equals(analysis.getRepositoryFullName()))
                    .collect(Collectors.toList());
        }

        return allPrs;
    }

    @Transactional(readOnly = true)
    public Page<Commit> getCommits(UUID analysisId, Pageable pageable) {
        DevelopmentAnalysis analysis = developmentAnalysisService.getById(analysisId);

        if (analysis.getRepositoryFullName() != null && !analysis.getRepositoryFullName().equals("*")) {
            return commitRepository.findByDatasourceIdAndRepositoryFullName(
                    analysis.getDatasourceId(),
                    analysis.getRepositoryFullName(),
                    pageable);
        }

        return commitRepository.findByDatasourceId(analysis.getDatasourceId(), pageable);
    }

    @Transactional(readOnly = true)
    public Page<PullRequest> getPullRequests(UUID analysisId, Pageable pageable) {
        DevelopmentAnalysis analysis = developmentAnalysisService.getById(analysisId);

        if (analysis.getRepositoryFullName() != null && !analysis.getRepositoryFullName().equals("*")) {
            return pullRequestRepository.findByDatasourceIdAndTargetRepoFullName(
                    analysis.getDatasourceId(),
                    analysis.getRepositoryFullName(),
                    pageable);
        }

        return pullRequestRepository.findByDatasourceId(analysis.getDatasourceId(), pageable);
    }
}
