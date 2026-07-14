package com.bemacro.git.application.service;

import com.bemacro.git.application.port.output.PullRequestCommitRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Service for calculating work type metrics for Pull Requests based on their commits.
 * All calculations are done at runtime - no pre-computed values used.
 *
 * Work Type Classification (aligned with Pluralsight Flow):
 * - NEW_WORK: Completely new lines added
 * - CHURN: Same author modifying their own recent code (within threshold)
 * - HELP_OTHERS: Different author modifying someone's recent code (within threshold)
 * - REFACTOR: Any modification to code older than threshold (regardless of author)
 *
 * PR metrics are aggregated from all commits belonging to the PR.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class PrMetricsCalculator {

    private final CommitMetricsCalculator commitMetricsCalculator;
    private final CommitRepository commitRepository;
    private final PullRequestCommitRepository pullRequestCommitRepository;

    public PrMetricsCalculator(
            CommitMetricsCalculator commitMetricsCalculator,
            CommitRepository commitRepository,
            PullRequestCommitRepository pullRequestCommitRepository) {
        this.commitMetricsCalculator = commitMetricsCalculator;
        this.commitRepository = commitRepository;
        this.pullRequestCommitRepository = pullRequestCommitRepository;
    }

    /**
     * Calculates work type metrics for a Pull Request using its commits.
     *
     * @param pullRequest the Pull Request to analyze
     * @param settings    effective analysis settings (contains churnThresholdDays)
     * @return calculated metrics
     */
    public PrWorkTypeMetrics calculate(PullRequest pullRequest, DevelopmentAnalysisSettingsSnapshot settings) {
        UUID prId = pullRequest.getId();

        // Get all commit relationships for this PR (ordered)
        List<com.bemacro.git.domain.entity.PullRequestCommit> relationships =
                pullRequestCommitRepository.findByPrIdOrderByOrderIndexAsc(prId);

        if (relationships.isEmpty()) {
            log.debug("No commits found for PR {}", prId);
            return PrWorkTypeMetrics.empty();
        }

        // Fetch all commits, counting lookup failures so they are surfaced (not silently swallowed)
        AtomicInteger commitLookupFailures = new AtomicInteger(0);
        List<Commit> commits = new ArrayList<>();
        for (com.bemacro.git.domain.entity.PullRequestCommit rel : relationships) {
            try {
                Commit commit = commitRepository.findBySha(rel.getCommitSha()).orElse(null);
                if (commit != null) {
                    commits.add(commit);
                }
            } catch (DataAccessException e) {
                commitLookupFailures.incrementAndGet();
                log.warn("Failed to fetch commit {} for PR {}: {}",
                        rel.getCommitSha(), prId, e.getMessage());
            }
        }

        if (commitLookupFailures.get() > 0) {
            log.error("PrMetricsCalculator: {} commit(s) failed lookup for PR {} (metrics may be under-calculated)",
                    commitLookupFailures.get(), prId);
        }

        if (commits.isEmpty()) {
            log.debug("No valid commits found for PR {}", prId);
            return PrWorkTypeMetrics.empty();
        }

        // Aggregate metrics from all commits
        int totalNewLines = 0;
        int totalRefactorLines = 0;
        int totalChurnLines = 0;
        int totalHelpOthersLines = 0;
        int totalDeletedLines = 0;
        int totalCommits = commits.size();

        WorkTypeBreakdown totalBreakdown = WorkTypeBreakdown.empty();

        for (Commit commit : commits) {
            CommitMetricsCalculator.GitWorkTypeMetrics metrics =
                    commitMetricsCalculator.calculate(commit, settings);

            totalNewLines += metrics.newLines();
            totalRefactorLines += metrics.refactorLines();
            totalChurnLines += metrics.churnLines();
            totalHelpOthersLines += metrics.helpOthersLines();
            totalDeletedLines += metrics.linesDeleted();

            // Aggregate work type breakdown
            WorkTypeBreakdown commitBreakdown = metrics.toWorkTypeBreakdown();
            totalBreakdown = totalBreakdown.add(commitBreakdown);
        }

        // Calculate contribution score (impact)
        double contributionScore = calculateContributionScore(totalBreakdown, settings);

        log.debug("Metrics for PR {}: commits={}, new={}, refactor={}, churn={}, helpOthers={}, score={}",
                prId, totalCommits, totalNewLines, totalRefactorLines, totalChurnLines,
                totalHelpOthersLines, contributionScore);

        return PrWorkTypeMetrics.builder()
                .commitCount(totalCommits)
                .newLines(totalNewLines)
                .refactorLines(totalRefactorLines)
                .churnLines(totalChurnLines)
                .helpOthersLines(totalHelpOthersLines)
                .deletedLines(totalDeletedLines)
                .workTypeBreakdown(totalBreakdown)
                .contributionScore(contributionScore)
                .build();
    }

    /**
     * Calculates contribution score based on work type breakdown.
     * Churn is excluded as it represents rework, not new value.
     */
    private double calculateContributionScore(WorkTypeBreakdown breakdown, DevelopmentAnalysisSettingsSnapshot settings) {
        // Use the same logic as commit contribution score
        return breakdown.newWorkLines()
                + breakdown.refactorLines()
                + breakdown.helpOthersLines();
    }

    /**
     * Work type metrics record for a Pull Request.
     * Aggregated from all commits in the PR.
     */
    @Builder
    public record PrWorkTypeMetrics(
            int commitCount,
            int newLines,
            int refactorLines,
            int churnLines,
            int helpOthersLines,
            int deletedLines,
            WorkTypeBreakdown workTypeBreakdown,
            double contributionScore
    ) {
        /**
         * Total lines changed.
         */
        public int totalChanges() {
            return newLines + refactorLines + churnLines + helpOthersLines + deletedLines;
        }

        /**
         * Impact score (value creation).
         * Churn is excluded as it represents rework, not new value.
         */
        public int impactScore() {
            return newLines + refactorLines + helpOthersLines;
        }

        /**
         * Churn ratio (self-rework percentage).
         */
        public double churnRatio() {
            int total = totalChanges();
            return total > 0 ? (double) churnLines / total : 0.0;
        }

        /**
         * Dominant work type by line count (NEW_WORK, CHURN, REFACTOR, HELP_OTHERS).
         */
        public String dominantWorkType() {
            int max = Math.max(Math.max(newLines, churnLines), Math.max(refactorLines, helpOthersLines));
            if (max == 0) return "NEW_WORK";
            if (newLines == max) return "NEW_WORK";
            if (churnLines == max) return "CHURN";
            if (refactorLines == max) return "REFACTOR";
            return "HELP_OTHERS";
        }

        /**
         * Empty metrics for PRs with no commits.
         */
        public static PrWorkTypeMetrics empty() {
            return PrWorkTypeMetrics.builder()
                    .commitCount(0)
                    .newLines(0)
                    .refactorLines(0)
                    .churnLines(0)
                    .helpOthersLines(0)
                    .deletedLines(0)
                    .workTypeBreakdown(WorkTypeBreakdown.empty())
                    .contributionScore(0.0)
                    .build();
        }
    }
}
