package com.bemacro.git.application.service;

import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Service for calculating and persisting commit metrics.
 * Metrics are calculated from raw file change data and stored in the database
 * for efficient querying in widgets and bottleneck analysis.
 *
 * @author BeMacro
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommitMetricsPersistenceService {

    private final CommitRepository commitRepository;
    private final DevelopmentAnalysisSettingsService settingsService;
    private final CommitMetricsCalculator commitMetricsCalculator;

    /**
     * Default batch size for metrics calculation.
     */
    private static final int DEFAULT_BATCH_SIZE = 500;

    /**
     * Calculates and persists metrics for all commits in an analysis that need calculation.
     *
     * @param analysisId the analysis ID
     * @return number of commits processed
     */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public int calculateAndPersistMetrics(UUID analysisId) {
        return calculateAndPersistMetrics(analysisId, DEFAULT_BATCH_SIZE);
    }

    /**
     * Calculates and persists metrics for commits in an analysis that need calculation.
     *
     * @param analysisId the analysis ID
     * @param batchSize  max commits to process per batch
     * @return number of commits processed
     */
    /**
     * REQUIRES_NEW: this is called as a best-effort post-sync/reanalysis step whose
     * callers deliberately catch and log its failures (see
     * AnalysisSyncService.runPostSyncSteps, AnalysisSyncTriggerService.triggerReanalysis).
     * With the default REQUIRED propagation, a failure here would silently mark the
     * caller's own (already-committed-looking) transaction rollback-only, discarding
     * unrelated work the caller had already done — running in its own sub-transaction
     * prevents that.
     */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public int calculateAndPersistMetrics(UUID analysisId, int batchSize) {
        log.info("Starting metrics calculation for analysis: {}", analysisId);

        DevelopmentAnalysisSettingsSnapshot settings = settingsService.getSettings(analysisId);
        String configHash = computeConfigHash(settings);

        int totalProcessed = 0;
        int batchCount = 0;

        while (true) {
            List<Commit> commitsNeedingCalculation = commitRepository.findCommitsNeedingMetricsCalculation(
                    analysisId, configHash, batchSize);

            if (commitsNeedingCalculation.isEmpty()) {
                break;
            }

            batchCount++;
            log.debug("Processing batch {} with {} commits", batchCount, commitsNeedingCalculation.size());

            for (Commit commit : commitsNeedingCalculation) {
                calculateAndUpdateMetrics(commit, settings, configHash);
            }

            // Save batch
            commitRepository.saveAll(commitsNeedingCalculation);
            totalProcessed += commitsNeedingCalculation.size();

            log.debug("Saved batch {}, total processed: {}", batchCount, totalProcessed);
        }

        log.info("Completed metrics calculation for analysis: {}. Total commits processed: {}",
                analysisId, totalProcessed);

        return totalProcessed;
    }

    /**
     * Calculates metrics for a single commit and updates its fields.
     */
    private void calculateAndUpdateMetrics(Commit commit, DevelopmentAnalysisSettingsSnapshot settings, String configHash) {
        CommitMetricsCalculator.GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);

        // Update commit with calculated metrics
        commit.setWorkTypeNewWorkLines(metrics.linesAdded());
        commit.setWorkTypeRefactorLines(metrics.refactorLines());
        commit.setWorkTypeChurnLines(metrics.churnLines());
        commit.setWorkTypeHelpOthersLines(metrics.helpOthersLines());
        commit.setWorkTypeDeletedLines(metrics.linesDeleted());

        // Calculate contribution score
        double contributionScore = calculateContributionScore(metrics, settings);
        commit.setContributionScore(contributionScore);

        // Set computed totals
        commit.setComputedTotalAdditions(metrics.linesAdded());
        commit.setComputedTotalDeletions(metrics.linesDeleted());
        commit.setComputedFilesChanged(commit.fileCount());

        // Set config hash and timestamp
        commit.setConfigHash(configHash);
        commit.setMetricsCalculatedAt(Instant.now());

        log.trace("Calculated metrics for commit {}: new={}, refactor={}, churn={}, helpOthers={}, score={}",
                commit.shortSha(), metrics.linesAdded(), metrics.refactorLines(),
                metrics.churnLines(), metrics.helpOthersLines(), contributionScore);
    }

    /**
     * Calculates contribution score using multipliers from settings.
     * Formula: (newWork * newMultiplier) + (refactor * refactorMultiplier) + (helpOthers * helpMultiplier) - (churn * churnMultiplier)
     */
    private double calculateContributionScore(CommitMetricsCalculator.GitWorkTypeMetrics metrics,
                                              DevelopmentAnalysisSettingsSnapshot settings) {
        return (metrics.newLines() * settings.newWorkMultiplier())
                + (metrics.refactorLines() * settings.refactorMultiplier())
                + (metrics.helpOthersLines() * settings.helpOthersMultiplier())
                - (metrics.churnLines() * settings.churnMultiplier());
    }

    /**
     * Computes a hash of settings that affect metrics calculation.
     * Used to detect when settings change and metrics need recalculation.
     */
    private String computeConfigHash(DevelopmentAnalysisSettingsSnapshot settings) {
        String settingsString = String.format("%d|%.2f|%.2f|%.2f|%.2f",
                settings.churnThresholdDays(),
                settings.newWorkMultiplier(),
                settings.refactorMultiplier(),
                settings.churnMultiplier(),
                settings.helpOthersMultiplier());

        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(settingsString.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.substring(0, 16); // Use first 16 chars for shorter hash
        } catch (NoSuchAlgorithmException e) {
            log.warn("SHA-256 not available, using simple hash");
            return String.valueOf(settingsString.hashCode());
        }
    }

    /**
     * Force recalculates metrics for all commits in an analysis.
     * This clears the metricsCalculatedAt for all commits before calculation.
     *
     * @param analysisId the analysis ID
     * @return number of commits processed
     */
    @Transactional
    public int forceRecalculateAllMetrics(UUID analysisId) {
        log.info("Force recalculating all metrics for analysis: {}", analysisId);

        // Find all commits for this analysis (using empty config hash to match all)
        DevelopmentAnalysisSettingsSnapshot settings = settingsService.getSettings(analysisId);
        String configHash = computeConfigHash(settings);

        // Use a non-matching hash to get all commits
        List<Commit> allCommits = commitRepository.findCommitsNeedingMetricsCalculation(
                analysisId, "force-recalc-" + System.currentTimeMillis(), Integer.MAX_VALUE);

        if (allCommits.isEmpty()) {
            log.info("No commits found for analysis: {}", analysisId);
            return 0;
        }

        log.info("Force recalculating metrics for {} commits", allCommits.size());

        for (Commit commit : allCommits) {
            calculateAndUpdateMetrics(commit, settings, configHash);
        }

        commitRepository.saveAll(allCommits);

        log.info("Completed force recalculation for analysis: {}. Total commits: {}", analysisId, allCommits.size());
        return allCommits.size();
    }
}
