package com.bemacro.git.application.service.metrics;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.EffectiveSettingsService;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.metrics.ComputedCommitMetrics;
import com.bemacro.git.domain.valueobject.metrics.ComputedPrMetrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service for recalculating metrics when config changes.
 * Runs asynchronously to avoid blocking user requests.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MetricRecalculationService {

    private final DevelopmentAnalysisRepository analysisRepository;
    private final CommitRepository commitRepository;
    private final PullRequestRepository pullRequestRepository;
    private final WorkTypeCalculator workTypeCalculator;
    private final PrMetricCalculator prMetricCalculator;
    private final EffectiveSettingsService effectiveSettingsService;
    private final ConfigHashService configHashService;
    private final MetricCacheService metricCacheService;

    /**
     * Triggers async recalculation for an analysis.
     * Called when config changes.
     */
    @Async
    public void triggerRecalculation(UUID analysisId) {
        log.info("Starting async metric recalculation for analysis: {}", analysisId);
        
        try {
            recalculateAll(analysisId);
            log.info("Completed metric recalculation for analysis: {}", analysisId);
        } catch (Exception e) {
            log.error("Failed to recalculate metrics for analysis: {}", analysisId, e);
        }
    }

    /**
     * Recalculates all metrics for an analysis.
     */
    @Transactional
    public void recalculateAll(UUID analysisId) {
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));
        
        EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(analysis);
        String newConfigHash = configHashService.calculateHash(settings);
        
        log.info("Recalculating metrics with config hash: {}", newConfigHash);
        
        // Recalculate commit metrics
        List<Commit> commits = commitRepository.findByDevelopmentAnalysisId(analysisId);
        int commitCount = recalculateCommitMetrics(commits, settings, newConfigHash);
        
        // Recalculate PR metrics
        List<PullRequest> prs = pullRequestRepository.findByDatasourceId(analysis.getDatasourceId());
        int prCount = recalculatePrMetrics(prs, commits);
        
        // Evict cache
        metricCacheService.evictForAnalysis(analysisId);
        
        log.info("Recalculated {} commits and {} PRs for analysis: {}", 
                commitCount, prCount, analysisId);
    }

    /**
     * Recalculates metrics after sync completion.
     * Called by sync service.
     */
    @Transactional
    public void recalculateAfterSync(UUID analysisId, List<Commit> newCommits, List<PullRequest> newPrs) {
        log.info("Recalculating metrics after sync for analysis: {} ({} commits, {} PRs)", 
                analysisId, newCommits.size(), newPrs.size());
        
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));
        
        EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(analysis);
        String configHash = configHashService.calculateHash(settings);
        
        // Calculate metrics for new commits
        for (Commit commit : newCommits) {
            ComputedCommitMetrics metrics = workTypeCalculator.calculateForCommit(commit, settings, configHash);
            commit.setComputedMetrics(metrics);
        }
        commitRepository.saveAll(newCommits);
        
        // Calculate metrics for new/updated PRs
        List<Commit> allCommits = commitRepository.findByDevelopmentAnalysisId(analysisId);
        for (PullRequest pr : newPrs) {
            List<Commit> linkedCommits = allCommits.stream()
                    .filter(c -> pr.getCommitShas().contains(c.getId().value()))
                    .toList();
            
            ComputedPrMetrics metrics = prMetricCalculator.calculateForPr(pr, linkedCommits);
            pr.setComputedMetrics(metrics);
        }
        pullRequestRepository.saveAll(newPrs);
        
        // Evict cache
        metricCacheService.evictForAnalysis(analysisId);
        
        log.info("Post-sync metric calculation completed for analysis: {}", analysisId);
    }

    // ============ Private Methods ============

    private int recalculateCommitMetrics(List<Commit> commits, EffectiveAnalysisSettings settings, String configHash) {
        int count = 0;
        for (Commit commit : commits) {
            if (commit.needsMetricRecalculation(configHash)) {
                ComputedCommitMetrics metrics = workTypeCalculator.calculateForCommit(commit, settings, configHash);
                commit.setComputedMetrics(metrics);
                commitRepository.save(commit);
                count++;
            }
        }
        return count;
    }

    private int recalculatePrMetrics(List<PullRequest> prs, List<Commit> allCommits) {
        int count = 0;
        for (PullRequest pr : prs) {
            List<Commit> linkedCommits = allCommits.stream()
                    .filter(c -> pr.getCommitShas().contains(c.getId().value()))
                    .toList();
            
            ComputedPrMetrics metrics = prMetricCalculator.calculateForPr(pr, linkedCommits);
            pr.setComputedMetrics(metrics);
            pullRequestRepository.save(pr);
            count++;
        }
        return count;
    }
}
