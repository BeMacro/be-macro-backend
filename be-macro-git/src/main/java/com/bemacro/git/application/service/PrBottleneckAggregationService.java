package com.bemacro.git.application.service;

import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.application.port.output.PrBottleneckRepository;
import com.bemacro.git.application.port.output.PullRequestCommitRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.PrBottleneck;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestCommit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for calculating and managing PR bottlenecks aggregated from commits.
 * Called after PR sync to calculate bottlenecks.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PrBottleneckAggregationService {

    private final PullRequestRepository pullRequestRepository;
    private final CommitRepository commitRepository;
    private final PullRequestCommitRepository prCommitRepository;
    private final PrBottleneckRepository prBottleneckRepository;
    private final CommitMetricsCalculator metricsCalculator;

    // Bottleneck type constants
    private static final String HIGH_CHURN = "HIGH_CHURN";
    private static final String LARGE_COMMITS = "LARGE_COMMITS";
    private static final String WORK_TYPE_IMBALANCE = "WORK_TYPE_IMBALANCE";
    private static final String MIXED_BOTTLENECKS = "MIXED_BOTTLENECKS";
    // Commits with zero measurable line changes (binary-only, blame-skipped, fully
    // excluded) — excluded from work-type-imbalance/churn percentage calculations
    // so "no data" doesn't silently inflate/deflate real work-type distributions.
    private static final String NO_DATA_WORK_TYPE = "NO_DATA";

    /**
     * Calculate and save all bottlenecks for a PR.
     * Called after PR sync.
     *
     * REQUIRES_NEW: runs in its own sub-transaction so a bottleneck calculation
     * failure (caught and tolerated by the caller) cannot mark the caller's own
     * transaction rollback-only and silently discard the whole PR sync batch.
     */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.REQUIRES_NEW)
    public void calculatePrBottlenecks(UUID prId, com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot settings) {
        PullRequest pr = pullRequestRepository.findById(prId)
                .orElseThrow(() -> new ResourceNotFoundException("PullRequest", prId));

        // Get PR's commits from relationship table (NO re-calculation!)
        List<PullRequestCommit> prCommits = prCommitRepository.findByPrIdOrderByOrderIndexAsc(prId);

        if (prCommits.isEmpty()) {
            log.debug("No commits found for PR {}", prId);
            return;
        }

        // Get actual commit entities
        List<Commit> commits = loadCommits(prCommits);

        if (commits.isEmpty()) {
            log.warn("No commit entities found for PR {}", prId);
            return;
        }

        log.info("Calculating bottlenecks for PR {} with {} commits", prId, commits.size());

        // Calculate each bottleneck type
        aggregateHighChurnBottleneck(pr, commits, settings);
        aggregateLargeCommitsBottleneck(pr, commits);
        aggregateWorkTypeImbalanceBottleneck(pr, commits, settings);
        aggregateMixedBottlenecks(pr, commits, settings);

        // Update PR's bottleneck list
        updatePrBottleneckList(pr);
    }

    /**
     * HIGH_CHURN: >= 40% of commits are CHURN work type
     */
    private void aggregateHighChurnBottleneck(
            PullRequest pr,
            List<Commit> commits,
            com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot settings
    ) {
        long measurableCount = commits.stream()
                .filter(c -> !NO_DATA_WORK_TYPE.equals(metricsCalculator.calculate(c, settings).dominantWorkType()))
                .count();
        long churnCount = commits.stream()
                .filter(c -> {
                    var metrics = metricsCalculator.calculate(c, settings);
                    return "CHURN".equals(metrics.dominantWorkType());
                })
                .count();

        double churnPercentage = measurableCount == 0 ? 0.0 : (churnCount * 100.0) / measurableCount;

        if (churnPercentage >= 40.0) {
            String severity = churnPercentage >= 60.0 ? "CRITICAL" : "WARNING";

            // Get affected commit SHAs (max 100)
            List<String> affectedShas = commits.stream()
                    .filter(c -> {
                        var metrics = metricsCalculator.calculate(c, settings);
                        return "CHURN".equals(metrics.dominantWorkType());
                    })
                    .limit(100)
                    .map(c -> c.getId().value())
                    .toList();

            savePrBottleneck(
                    pr.getId(),
                    HIGH_CHURN,
                    severity,
                    commits.size(),
                    (int) churnCount,
                    churnPercentage,
                    affectedShas
            );

            log.info("HIGH_CHURN bottleneck detected for PR {}: {}% churn commits", pr.getId(), churnPercentage);
        } else {
            // Below threshold, delete if exists
            prBottleneckRepository.deleteByPrIdAndBottleneckType(pr.getId(), HIGH_CHURN);
        }
    }

    /**
     * LARGE_COMMITS: Any commit > 1000 lines OR total > 5000 lines
     */
    private void aggregateLargeCommitsBottleneck(PullRequest pr, List<Commit> commits) {
        int totalLines = commits.stream()
                .mapToInt(c -> c.totalNewLines() + c.totalDeletedLines())
                .sum();

        List<Commit> largeCommits = commits.stream()
                .filter(c -> (c.totalNewLines() + c.totalDeletedLines()) > 1000)
                .toList();

        if (!largeCommits.isEmpty() || totalLines > 5000) {
            String severity = (largeCommits.size() >= 3 || totalLines > 10000)
                    ? "CRITICAL"
                    : "WARNING";

            List<String> affectedShas = largeCommits.stream()
                    .limit(100)
                    .map(c -> c.getId().value())
                    .toList();

            savePrBottleneck(
                    pr.getId(),
                    LARGE_COMMITS,
                    severity,
                    commits.size(),
                    largeCommits.size(),
                    commits.isEmpty() ? 0 : (largeCommits.size() * 100.0) / commits.size(),
                    affectedShas
            );

            log.info("LARGE_COMMITS bottleneck detected for PR {}: {} large commits, {} total lines",
                    pr.getId(), largeCommits.size(), totalLines);
        } else {
            prBottleneckRepository.deleteByPrIdAndBottleneckType(pr.getId(), LARGE_COMMITS);
        }
    }

    /**
     * WORK_TYPE_IMBALANCE: > 80% commits are same work type
     */
    private void aggregateWorkTypeImbalanceBottleneck(
            PullRequest pr,
            List<Commit> commits,
            com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot settings
    ) {
        Map<String, Long> workTypeCounts = commits.stream()
                .collect(Collectors.groupingBy(
                        c -> {
                            var metrics = metricsCalculator.calculate(c, settings);
                            return metrics.dominantWorkType();
                        },
                        Collectors.counting()
                ));
        workTypeCounts.remove(NO_DATA_WORK_TYPE);
        long measurableCount = workTypeCounts.values().stream().mapToLong(Long::longValue).sum();

        Map.Entry<String, Long> dominant = workTypeCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .orElse(null);

        if (dominant != null && measurableCount > 0) {
            double dominantPercentage = (dominant.getValue() * 100.0) / measurableCount;

            if (dominantPercentage > 80.0) {
                List<String> affectedShas = commits.stream()
                        .filter(c -> {
                            var metrics = metricsCalculator.calculate(c, settings);
                            return dominant.getKey().equals(metrics.dominantWorkType());
                        })
                        .limit(100)
                        .map(c -> c.getId().value())
                        .toList();

                savePrBottleneck(
                        pr.getId(),
                        WORK_TYPE_IMBALANCE,
                        "INFO",
                        commits.size(),
                        dominant.getValue().intValue(),
                        dominantPercentage,
                        affectedShas
                );

                log.info("WORK_TYPE_IMBALANCE detected for PR {}: {}% {} commits",
                        pr.getId(), dominantPercentage, dominant.getKey());
                return;
            }
        }

        prBottleneckRepository.deleteByPrIdAndBottleneckType(pr.getId(), WORK_TYPE_IMBALANCE);
    }

    /**
     * MIXED_BOTTLENECKS: 2+ different bottleneck types detected
     */
    private void aggregateMixedBottlenecks(
            PullRequest pr,
            List<Commit> commits,
            com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot settings
    ) {
        List<String> violations = new ArrayList<>();

        if (hasHighChurn(commits, settings)) violations.add(HIGH_CHURN);
        if (hasLargeCommits(commits)) violations.add(LARGE_COMMITS);
        if (hasWorkTypeImbalance(commits, settings)) violations.add(WORK_TYPE_IMBALANCE);

        if (violations.size() >= 2) {
            savePrBottleneck(
                    pr.getId(),
                    MIXED_BOTTLENECKS,
                    "WARNING",
                    commits.size(),
                    violations.size(),
                    violations.size() * 100.0 / commits.size(),
                    Collections.emptyList() // No specific commits
            );

            log.info("MIXED_BOTTLENECKS detected for PR {}: {}", pr.getId(), violations);
        } else {
            prBottleneckRepository.deleteByPrIdAndBottleneckType(pr.getId(), MIXED_BOTTLENECKS);
        }
    }

    private void savePrBottleneck(
            UUID prId,
            String type,
            String severity,
            int totalCommits,
            int affectedCommits,
            double affectedPercentage,
            List<String> affectedShas
    ) {
        // Upsert: remove existing so unique (pr_id, bottleneck_type) is not violated on re-run
        prBottleneckRepository.deleteByPrIdAndBottleneckType(prId, type);

        PrBottleneck bottleneck = PrBottleneck.builder()
                .prId(prId)
                .bottleneckType(type)
                .severity(severity)
                .totalCommits(totalCommits)
                .affectedCommits(affectedCommits)
                .affectedPercentage(affectedPercentage)
                .affectedCommitShas(affectedShas)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        prBottleneckRepository.save(bottleneck);
    }

    private void updatePrBottleneckList(PullRequest pr) {
        List<PrBottleneck> bottlenecks = prBottleneckRepository.findByPrId(pr.getId());

        List<String> bottleneckTypes = bottlenecks.stream()
                .map(PrBottleneck::getBottleneckType)
                .toList();

        pr.setBottlenecks(bottleneckTypes);
        pullRequestRepository.save(pr);

        log.debug("Updated PR {} bottleneck list: {}", pr.getId(), bottleneckTypes);
    }

    private List<Commit> loadCommits(List<PullRequestCommit> prCommits) {
        Set<String> shas = prCommits.stream()
                .map(PullRequestCommit::getCommitSha)
                .collect(Collectors.toSet());

        if (shas.isEmpty()) {
            return new ArrayList<>();
        }

        // Single batch lookup instead of one findBySha() call per commit
        return commitRepository.findAll(
                com.bemacro.git.domain.query.CommitFilterCriteria.builder().commitShas(shas).build());
    }

    // Helper methods
    private boolean hasHighChurn(List<Commit> commits, com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot settings) {
        long measurableCount = commits.stream()
                .filter(c -> !NO_DATA_WORK_TYPE.equals(metricsCalculator.calculate(c, settings).dominantWorkType()))
                .count();
        long churnCount = commits.stream()
                .filter(c -> {
                    var metrics = metricsCalculator.calculate(c, settings);
                    return "CHURN".equals(metrics.dominantWorkType());
                })
                .count();
        return measurableCount > 0 && (churnCount * 100.0) / measurableCount >= 40.0;
    }

    private boolean hasLargeCommits(List<Commit> commits) {
        return commits.stream()
                .anyMatch(c -> (c.totalNewLines() + c.totalDeletedLines()) > 1000);
    }

    private boolean hasWorkTypeImbalance(List<Commit> commits, com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot settings) {
        Map<String, Long> counts = commits.stream()
                .collect(Collectors.groupingBy(
                        c -> {
                            var metrics = metricsCalculator.calculate(c, settings);
                            return metrics.dominantWorkType();
                        },
                        Collectors.counting()
                ));
        counts.remove(NO_DATA_WORK_TYPE);
        long measurableCount = counts.values().stream().mapToLong(Long::longValue).sum();

        if (measurableCount == 0) {
            return false;
        }

        Optional<Double> maxPercentage = counts.values().stream()
                .map(count -> (count * 100.0) / measurableCount)
                .max(Double::compare);

        return maxPercentage.isPresent() && maxPercentage.get() > 80.0;
    }
}
