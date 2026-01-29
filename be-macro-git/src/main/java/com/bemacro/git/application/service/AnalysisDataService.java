package com.bemacro.git.application.service;

import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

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
        CommitFilterCriteria criteria = buildCommitCriteria(analysis);
        return commitRepository.find(criteria, Pageable.unpaged()).getContent();
    }

    @Transactional(readOnly = true)
    public List<PullRequest> getPullRequests(UUID analysisId) {
        DevelopmentAnalysis analysis = developmentAnalysisService.getById(analysisId);
        PullRequestFilterCriteria criteria = buildPullRequestCriteria(analysis);
        return pullRequestRepository.find(criteria, Pageable.unpaged()).getContent();
    }

    @Transactional(readOnly = true)
    public Page<Commit> getCommits(UUID analysisId, Pageable pageable) {
        DevelopmentAnalysis analysis = developmentAnalysisService.getById(analysisId);
        CommitFilterCriteria criteria = buildCommitCriteria(analysis);
        return commitRepository.find(criteria, pageable);
    }

    @Transactional(readOnly = true)
    public Page<PullRequest> getPullRequests(UUID analysisId, Pageable pageable) {
        DevelopmentAnalysis analysis = developmentAnalysisService.getById(analysisId);
        PullRequestFilterCriteria criteria = buildPullRequestCriteria(analysis);
        return pullRequestRepository.find(criteria, pageable);
    }

    private CommitFilterCriteria buildCommitCriteria(DevelopmentAnalysis analysis) {
        CommitFilterCriteria.CommitFilterCriteriaBuilder builder = CommitFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId());
        if (analysis.getRepositoryFullName() != null && !analysis.getRepositoryFullName().equals("*")) {
            builder.repositoryFullName(analysis.getRepositoryFullName());
        }
        return builder.build();
    }

    private PullRequestFilterCriteria buildPullRequestCriteria(DevelopmentAnalysis analysis) {
        PullRequestFilterCriteria.PullRequestFilterCriteriaBuilder builder = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId());
        if (analysis.getRepositoryFullName() != null && !analysis.getRepositoryFullName().equals("*")) {
            builder.targetRepoFullName(analysis.getRepositoryFullName());
        }
        return builder.build();
    }
}
