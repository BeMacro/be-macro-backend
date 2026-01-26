package com.bemacro.git.application.service.metrics;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.EffectiveSettingsService;
import com.bemacro.git.application.service.ExcludedCommitService;
import com.bemacro.git.application.service.metrics.dto.*;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.metrics.ComputedCommitMetrics;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.integration.core.model.PullRequestState;
import com.bemacro.settings.application.service.RuleEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Facade service for metric calculations and aggregations.
 * Entry point for all metric-related operations.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MetricOrchestrationService {

        private final DevelopmentAnalysisRepository analysisRepository;
        private final CommitRepository commitRepository;
        private final PullRequestRepository pullRequestRepository;
        private final WorkTypeCalculator workTypeCalculator;
        private final PrMetricCalculator prMetricCalculator;
        private final EffectiveSettingsService effectiveSettingsService;
        private final ConfigHashService configHashService;
        private final MetricCacheService metricCacheService;
        private final RuleEvaluationService ruleEvaluationService;
        private final ExcludedCommitService excludedCommitService;

        /**
         * Gets overview metrics for an analysis within a date range.
         * Uses cache when available, calculates and caches on miss.
         */
        @Transactional(readOnly = true)
        public OverviewMetricsDto getOverviewMetrics(UUID analysisId, LocalDate startDate, LocalDate endDate) {
                log.info("Getting overview metrics for analysis: {}, range: {} to {}",
                                analysisId, startDate, endDate);

                // Check cache first
                var cached = metricCacheService.getOverviewMetrics(analysisId, startDate, endDate);
                if (cached.isPresent()) {
                        log.debug("Returning cached overview metrics for analysis: {}", analysisId);
                        return cached.get();
                }

                // Cache miss - calculate metrics
                log.info("Cache miss, calculating overview metrics for analysis: {}", analysisId);

                DevelopmentAnalysis analysis = getAnalysis(analysisId);
                EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(analysis);
                String currentConfigHash = configHashService.calculateHash(settings);

                // Get commits and PRs for date range
                List<Commit> commits = getCommitsInRange(analysisId, startDate, endDate);
                List<PullRequest> prs = getPrsInRange(analysis.getDatasourceId(), startDate, endDate);

                // Filter out excluded commits
                Set<String> excludedShas = excludedCommitService.getExcludedCommitShas(analysisId);
                if (!excludedShas.isEmpty()) {
                        log.debug("Filtering out {} excluded commits from overview metrics", excludedShas.size());
                        commits = commits.stream()
                                        .filter(c -> c.getId() != null && !excludedShas.contains(c.getId().value()))
                                        .toList();
                }

                // Check if any commits need recalculation
                boolean needsRecalc = commits.stream()
                                .anyMatch(c -> c.needsMetricRecalculation(currentConfigHash));

                // Ensure metrics are calculated for commits that need it
                if (needsRecalc) {
                        log.info("Some commits need metric recalculation, computing...");
                        recalculateCommitMetrics(commits, settings, currentConfigHash);
                }

                // Aggregate metrics
                OverviewMetricsDto.PrMetricsSummary prMetrics = aggregatePrMetrics(prs);
                OverviewMetricsDto.CommitMetricsSummary commitMetrics = aggregateCommitMetrics(commits, startDate,
                                endDate);
                OverviewMetricsDto.WorkTypeDistribution workTypeDistribution = aggregateWorkTypeDistribution(commits);
                List<OverviewMetricsDto.ActivityTrendPoint> activityTrend = calculateActivityTrend(commits, prs,
                                startDate, endDate);
                List<OverviewMetricsDto.ContributorSummary> topContributors = calculateTopContributors(commits, prs, 5);

                OverviewMetricsDto result = OverviewMetricsDto.builder()
                                .prMetrics(prMetrics)
                                .commitMetrics(commitMetrics)
                                .workTypeDistribution(workTypeDistribution)
                                .activityTrend(activityTrend)
                                .topContributors(topContributors)
                                .startDate(startDate)
                                .endDate(endDate)
                                .isRecalculating(false)
                                .build();

                // Cache the result
                metricCacheService.cacheOverviewMetrics(analysisId, startDate, endDate, result);

                return result;
        }

        /**
         * Gets PR drill-down for a specific metric.
         */
        @Transactional(readOnly = true)
        public PrDrillDownDto getPrDrillDown(UUID analysisId, DrillDownRequest request) {
                log.info("Getting PR drill-down for analysis: {}, metric: {}", analysisId, request.metricType());

                DevelopmentAnalysis analysis = getAnalysis(analysisId);
                EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(analysis);
                List<PullRequest> prs = getPrsInRange(analysis.getDatasourceId(), request.startDate(),
                                request.endDate());

                // Get target value for the metric
                Double targetValue = getTargetForMetric(request.metricType(), settings, analysisId);

                // Filter and sort based on metric type
                List<PrDrillDownDto.PrMetricItem> items = prs.stream()
                                .map(pr -> mapToPrMetricItem(pr, request.metricType(), targetValue))
                                .filter(Objects::nonNull)
                                .sorted(getComparatorForMetric(request.metricType(), request.sortDir()))
                                .skip((long) request.page() * request.size())
                                .limit(request.size())
                                .toList();

                // Calculate aggregate
                double aggregateValue = calculateAggregateForMetric(prs, request.metricType());
                String status = determineStatus(aggregateValue, targetValue);

                return PrDrillDownDto.builder()
                                .metricName(request.metricType().name())
                                .aggregateValue(aggregateValue)
                                .targetValue(targetValue)
                                .status(status)
                                .items(items)
                                .totalItems(prs.size())
                                .page(request.page())
                                .size(request.size())
                                .build();
        }

        /**
         * Gets commit drill-down.
         */
        @Transactional(readOnly = true)
        public CommitDrillDownDto getCommitDrillDown(UUID analysisId, DrillDownRequest request) {
                log.info("Getting commit drill-down for analysis: {}", analysisId);

                DevelopmentAnalysis analysis = getAnalysis(analysisId);
                EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(analysis);
                String currentConfigHash = configHashService.calculateHash(settings);

                List<Commit> commits = getCommitsInRange(analysisId, request.startDate(), request.endDate());

                // Get excluded commit SHAs and filter them out
                Set<String> excludedShas = excludedCommitService.getExcludedCommitShas(analysisId);
                if (!excludedShas.isEmpty()) {
                        log.debug("Filtering out {} excluded commits from analysis {}", excludedShas.size(), analysisId);
                        commits = commits.stream()
                                        .filter(c -> c.getId() != null && !excludedShas.contains(c.getId().value()))
                                        .toList();
                }

                // Ensure metrics are calculated
                recalculateCommitMetrics(commits, settings, currentConfigHash);

                // Filter by work type if specified
                if (request.workTypeFilter() != null && !request.workTypeFilter().isEmpty()) {
                        WorkTypeBreakdown.WorkType filterType = WorkTypeBreakdown.WorkType
                                        .valueOf(request.workTypeFilter());
                        commits = commits.stream()
                                        .filter(c -> c.hasComputedMetrics() &&
                                                        c.getComputedMetrics().workTypeBreakdown()
                                                                        .dominantWorkType() == filterType)
                                        .toList();
                }

                // Aggregate work type
                WorkTypeBreakdown aggregated = commits.stream()
                                .filter(Commit::hasComputedMetrics)
                                .map(c -> c.getComputedMetrics().workTypeBreakdown())
                                .reduce(WorkTypeBreakdown.empty(), WorkTypeBreakdown::add);

                // Paginate
                List<CommitDrillDownDto.CommitMetricItem> items = commits.stream()
                                .sorted(Comparator.comparing(Commit::getAuthorDate).reversed())
                                .skip((long) request.page() * request.size())
                                .limit(request.size())
                                .map(this::mapToCommitMetricItem)
                                .toList();

                return CommitDrillDownDto.builder()
                                .metricName("COMMITS")
                                .totalCommits(commits.size())
                                .aggregatedWorkType(aggregated)
                                .items(items)
                                .totalItems(commits.size())
                                .page(request.page())
                                .size(request.size())
                                .build();
        }

        // ============ Private Helper Methods ============

        private DevelopmentAnalysis getAnalysis(UUID analysisId) {
                return analysisRepository.findById(analysisId)
                                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));
        }

        private List<Commit> getCommitsInRange(UUID analysisId, LocalDate start, LocalDate end) {
                // Get the analysis to find datasourceId and repository filter
                DevelopmentAnalysis analysis = getAnalysis(analysisId);
                UUID datasourceId = analysis.getDatasourceId();
                String repoFullName = analysis.getRepositoryFullName();

                // Get commits by datasource and filter by date
                List<Commit> allCommits;
                if (repoFullName != null && !repoFullName.contains("*")) {
                        // Single repository mode
                        allCommits = commitRepository.findByDatasourceId(datasourceId).stream()
                                        .filter(c -> repoFullName.equals(c.getRepositoryFullName()))
                                        .toList();
                } else if (repoFullName != null && repoFullName.endsWith("/*")) {
                        // Organization mode - filter by org prefix
                        String orgPrefix = repoFullName.replace("/*", "/");
                        allCommits = commitRepository.findByDatasourceId(datasourceId).stream()
                                        .filter(c -> c.getRepositoryFullName() != null
                                                        && c.getRepositoryFullName().startsWith(orgPrefix))
                                        .toList();
                } else {
                        // All repositories
                        allCommits = commitRepository.findByDatasourceId(datasourceId);
                }

                // Filter by date range
                Instant startInstant = start.atStartOfDay().toInstant(ZoneOffset.UTC);
                Instant endInstant = end.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);

                return allCommits.stream()
                                .filter(c -> c.getAuthorDate() != null)
                                .filter(c -> !c.getAuthorDate().isBefore(startInstant)
                                                && c.getAuthorDate().isBefore(endInstant))
                                .toList();
        }

        private List<PullRequest> getPrsInRange(UUID datasourceId, LocalDate start, LocalDate end) {
                // For now, get all PRs and filter - can be optimized with repository method
                return pullRequestRepository.findByDatasourceId(datasourceId).stream()
                                .filter(pr -> pr.getCreatedAt() != null)
                                .filter(pr -> {
                                        LocalDate prDate = pr.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
                                        return !prDate.isBefore(start) && !prDate.isAfter(end);
                                })
                                .toList();
        }

        private void recalculateCommitMetrics(List<Commit> commits, EffectiveAnalysisSettings settings,
                        String configHash) {
                for (Commit commit : commits) {
                        if (commit.needsMetricRecalculation(configHash)) {
                                ComputedCommitMetrics metrics = workTypeCalculator.calculateForCommit(commit, settings,
                                                configHash);
                                commit.setComputedMetrics(metrics);
                                // Note: In production, we'd batch save these
                        }
                }
        }

        private OverviewMetricsDto.PrMetricsSummary aggregatePrMetrics(List<PullRequest> prs) {
                if (prs.isEmpty()) {
                        return OverviewMetricsDto.PrMetricsSummary.builder()
                                        .avgTimeToMergeHours(0)
                                        .avgTimeToFirstReviewHours(0)
                                        .avgReviewRounds(0)
                                        .firstPassApprovalRate(0)
                                        .prThroughput(0)
                                        .reviewCoverage(0)
                                        .reworkRate(0)
                                        .sizeDistribution(Map.of())
                                        .totalPrs(0)
                                        .build();
                }

                double avgMergeTime = prs.stream()
                                .filter(pr -> pr.timeToMergeHours() != null)
                                .mapToLong(PullRequest::timeToMergeHours)
                                .average()
                                .orElse(0);

                double avgFirstReview = prs.stream()
                                .filter(pr -> pr.timeToFirstReviewHours() != null)
                                .mapToLong(PullRequest::timeToFirstReviewHours)
                                .average()
                                .orElse(0);

                double avgReviewRounds = prs.stream()
                                .mapToInt(PullRequest::countReviewRounds)
                                .average()
                                .orElse(0);

                long firstPassCount = prs.stream()
                                .filter(PullRequest::isFirstPassApproval)
                                .count();
                double firstPassRate = (double) firstPassCount / prs.size() * 100;

                int merged = (int) prs.stream()
                                .filter(pr -> pr.getState() == PullRequestState.MERGED)
                                .count();

                long reviewed = prs.stream()
                                .filter(pr -> pr.reviewerCount() >= 2)
                                .count();
                double reviewCoverage = (double) reviewed / prs.size() * 100;

                // Size distribution
                Map<String, Double> sizeDistribution = prs.stream()
                                .filter(PullRequest::hasComputedMetrics)
                                .collect(Collectors.groupingBy(
                                                pr -> pr.getComputedMetrics().sizeCategory().name(),
                                                Collectors.collectingAndThen(Collectors.counting(),
                                                                count -> count * 100.0 / prs.size())));

                return OverviewMetricsDto.PrMetricsSummary.builder()
                                .avgTimeToMergeHours(avgMergeTime)
                                .avgTimeToFirstReviewHours(avgFirstReview)
                                .avgReviewRounds(avgReviewRounds)
                                .firstPassApprovalRate(firstPassRate)
                                .prThroughput(merged)
                                .reviewCoverage(reviewCoverage)
                                .reworkRate(0) // TODO: Calculate from commit churn
                                .sizeDistribution(sizeDistribution)
                                .totalPrs(prs.size())
                                .build();
        }

        private OverviewMetricsDto.CommitMetricsSummary aggregateCommitMetrics(
                        List<Commit> commits, LocalDate start, LocalDate end) {

                if (commits.isEmpty()) {
                        return OverviewMetricsDto.CommitMetricsSummary.builder()
                                        .totalCommits(0)
                                        .avgCommitsPerDay(0)
                                        .activeContributors(0)
                                        .avgCommitSize(0)
                                        .activeDays(0)
                                        .build();
                }

                long daysBetween = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
                double avgPerDay = (double) commits.size() / daysBetween;

                int activeContributors = (int) commits.stream()
                                .map(c -> c.getAuthor().email())
                                .distinct()
                                .count();

                double avgSize = commits.stream()
                                .mapToInt(c -> c.totalNewLines() + c.totalDeletedLines())
                                .average()
                                .orElse(0);

                int activeDays = (int) commits.stream()
                                .map(c -> c.getAuthorDate().atZone(ZoneOffset.UTC).toLocalDate())
                                .distinct()
                                .count();

                return OverviewMetricsDto.CommitMetricsSummary.builder()
                                .totalCommits(commits.size())
                                .avgCommitsPerDay(avgPerDay)
                                .activeContributors(activeContributors)
                                .avgCommitSize(avgSize)
                                .activeDays(activeDays)
                                .build();
        }

        private OverviewMetricsDto.WorkTypeDistribution aggregateWorkTypeDistribution(List<Commit> commits) {
                WorkTypeBreakdown total = commits.stream()
                                .filter(Commit::hasComputedMetrics)
                                .map(c -> c.getComputedMetrics().workTypeBreakdown())
                                .reduce(WorkTypeBreakdown.empty(), WorkTypeBreakdown::add);

                return OverviewMetricsDto.WorkTypeDistribution.builder()
                                .newWorkPercentage(total.newWorkPercentage())
                                .refactorPercentage(total.refactorPercentage())
                                .churnPercentage(total.churnPercentage())
                                .helpOthersPercentage(total.helpOthersPercentage())
                                .totalLines(total.totalActiveLines())
                                .dominantType(total.dominantWorkType())
                                .build();
        }

        private List<OverviewMetricsDto.ActivityTrendPoint> calculateActivityTrend(
                        List<Commit> commits, List<PullRequest> prs, LocalDate start, LocalDate end) {

                List<OverviewMetricsDto.ActivityTrendPoint> trend = new ArrayList<>();

                Map<LocalDate, Long> commitsByDate = commits.stream()
                                .collect(Collectors.groupingBy(
                                                c -> c.getAuthorDate().atZone(ZoneOffset.UTC).toLocalDate(),
                                                Collectors.counting()));

                Map<LocalDate, Long> prsMergedByDate = prs.stream()
                                .filter(pr -> pr.getMergedAt() != null)
                                .collect(Collectors.groupingBy(
                                                pr -> pr.getMergedAt().atZone(ZoneOffset.UTC).toLocalDate(),
                                                Collectors.counting()));

                Map<LocalDate, Long> prsOpenedByDate = prs.stream()
                                .collect(Collectors.groupingBy(
                                                pr -> pr.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate(),
                                                Collectors.counting()));

                for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
                        trend.add(OverviewMetricsDto.ActivityTrendPoint.builder()
                                        .date(date)
                                        .commits(commitsByDate.getOrDefault(date, 0L).intValue())
                                        .prsMerged(prsMergedByDate.getOrDefault(date, 0L).intValue())
                                        .prsOpened(prsOpenedByDate.getOrDefault(date, 0L).intValue())
                                        .build());
                }

                return trend;
        }

        private List<OverviewMetricsDto.ContributorSummary> calculateTopContributors(
                        List<Commit> commits, List<PullRequest> prs, int limit) {

                Map<String, List<Commit>> commitsByAuthor = commits.stream()
                                .collect(Collectors.groupingBy(c -> c.getAuthor().email()));

                Map<String, Long> prCountByAuthor = prs.stream()
                                .collect(Collectors.groupingBy(
                                                pr -> pr.getAuthor().email(),
                                                Collectors.counting()));

                return commitsByAuthor.entrySet().stream()
                                .map(entry -> {
                                        String email = entry.getKey();
                                        List<Commit> authorCommits = entry.getValue();

                                        String name = authorCommits.get(0).getAuthor().name();
                                        int commitCount = authorCommits.size();
                                        int prCount = prCountByAuthor.getOrDefault(email, 0L).intValue();

                                        WorkTypeBreakdown aggregated = authorCommits.stream()
                                                        .filter(Commit::hasComputedMetrics)
                                                        .map(c -> c.getComputedMetrics().workTypeBreakdown())
                                                        .reduce(WorkTypeBreakdown.empty(), WorkTypeBreakdown::add);

                                        double totalScore = authorCommits.stream()
                                                        .filter(Commit::hasComputedMetrics)
                                                        .mapToDouble(c -> c.getComputedMetrics().contributionScore())
                                                        .sum();

                                        return OverviewMetricsDto.ContributorSummary.builder()
                                                        .email(email)
                                                        .name(name)
                                                        .commitCount(commitCount)
                                                        .prCount(prCount)
                                                        .contributionScore(totalScore)
                                                        .dominantWorkType(aggregated.dominantWorkType())
                                                        .dominantWorkTypePercentage(getDominantPercentage(aggregated))
                                                        .build();
                                })
                                .sorted(Comparator.comparingDouble(
                                                OverviewMetricsDto.ContributorSummary::contributionScore).reversed())
                                .limit(limit)
                                .toList();
        }

        private double getDominantPercentage(WorkTypeBreakdown breakdown) {
                return switch (breakdown.dominantWorkType()) {
                        case NEW_WORK -> breakdown.newWorkPercentage();
                        case REFACTOR -> breakdown.refactorPercentage();
                        case CHURN -> breakdown.churnPercentage();
                        case HELP_OTHERS -> breakdown.helpOthersPercentage();
                };
        }

        private PrDrillDownDto.PrMetricItem mapToPrMetricItem(PullRequest pr, DrillDownRequest.MetricType metricType,
                        Double targetValue) {
                Double metricValue = switch (metricType) {
                        case TIME_TO_MERGE ->
                                pr.timeToMergeHours() != null ? pr.timeToMergeHours().doubleValue() : null;
                        case TIME_TO_FIRST_REVIEW ->
                                pr.timeToFirstReviewHours() != null ? pr.timeToFirstReviewHours().doubleValue() : null;
                        case REVIEW_ROUNDS -> (double) pr.countReviewRounds();
                        default -> null;
                };

                if (metricValue == null && (metricType == DrillDownRequest.MetricType.TIME_TO_MERGE ||
                                metricType == DrillDownRequest.MetricType.TIME_TO_FIRST_REVIEW)) {
                        return null; // Filter out PRs without the required data
                }

                return PrDrillDownDto.PrMetricItem.builder()
                                .id(pr.getId())
                                .number(pr.getNumber())
                                .title(pr.getTitle())
                                .author(pr.getAuthor().email())
                                .state(pr.getState())
                                .createdAt(pr.getCreatedAt())
                                .mergedAt(pr.getMergedAt())
                                .metricValue(metricValue)
                                .metricStatus(determineStatus(metricValue, targetValue))
                                .sizeCategory(pr.hasComputedMetrics() ? pr.getComputedMetrics().sizeCategory() : null)
                                .reviewRounds(pr.countReviewRounds())
                                .cycleTime(pr.hasComputedMetrics() ? pr.getComputedMetrics().cycleTimeBreakdown()
                                                : null)
                                .workType(pr.hasComputedMetrics() ? pr.getComputedMetrics().aggregatedWorkType() : null)
                                .commitCount(pr.getCommitShas().size())
                                .totalLines(pr.hasComputedMetrics() ? pr.getComputedMetrics().totalLinesChanged() : 0)
                                .build();
        }

        private CommitDrillDownDto.CommitMetricItem mapToCommitMetricItem(Commit commit) {
                return CommitDrillDownDto.CommitMetricItem.builder()
                                .sha(commit.getId().value())
                                .shortSha(commit.shortSha())
                                .message(commit.getMessage())
                                .authorEmail(commit.getAuthor().email())
                                .authorName(commit.getAuthor().name())
                                .authorDate(commit.getAuthorDate())
                                .workType(commit.hasComputedMetrics() ? commit.getComputedMetrics().workTypeBreakdown()
                                                : null)
                                .contributionScore(commit.hasComputedMetrics()
                                                ? commit.getComputedMetrics().contributionScore()
                                                : 0)
                                .totalAdditions(commit.totalNewLines())
                                .totalDeletions(commit.totalDeletedLines())
                                .filesChanged(commit.fileCount())
                                .build();
        }

        private Comparator<PrDrillDownDto.PrMetricItem> getComparatorForMetric(
                        DrillDownRequest.MetricType type, String sortDir) {

                Comparator<PrDrillDownDto.PrMetricItem> comparator = Comparator.comparing(
                                PrDrillDownDto.PrMetricItem::metricValue,
                                Comparator.nullsLast(Comparator.naturalOrder()));

                return "ASC".equalsIgnoreCase(sortDir) ? comparator : comparator.reversed();
        }

        private double calculateAggregateForMetric(List<PullRequest> prs, DrillDownRequest.MetricType type) {
                return switch (type) {
                        case TIME_TO_MERGE -> prs.stream()
                                        .filter(pr -> pr.timeToMergeHours() != null)
                                        .mapToLong(PullRequest::timeToMergeHours)
                                        .average().orElse(0);
                        case TIME_TO_FIRST_REVIEW -> prs.stream()
                                        .filter(pr -> pr.timeToFirstReviewHours() != null)
                                        .mapToLong(PullRequest::timeToFirstReviewHours)
                                        .average().orElse(0);
                        case REVIEW_ROUNDS -> prs.stream()
                                        .mapToInt(PullRequest::countReviewRounds)
                                        .average().orElse(0);
                        default -> 0;
                };
        }

        private Double getTargetForMetric(DrillDownRequest.MetricType type, EffectiveAnalysisSettings settings,
                        UUID analysisId) {
                return switch (type) {
                        case TIME_TO_MERGE -> (double) settings.mergeTimeTargetHours();
                        case TIME_TO_FIRST_REVIEW -> (double) settings.firstReviewTargetHours();
                        case REVIEW_ROUNDS -> {
                                // Fetch PING_PONG rule for this analysis
                                yield ruleEvaluationService.getAtomicRulesWithSelections(analysisId).stream()
                                                .filter(r -> "PING_PONG".equals(r.getRule().getCode()))
                                                .findFirst()
                                                .map(r -> r.getEffectiveWarningThreshold()) // Use warning threshold as
                                                                                            // target
                                                .orElse(1.5); // Fallback if rule not found
                        }
                        default -> null;
                };
        }

        private String determineStatus(Double value, Double target) {
                if (value == null || target == null)
                        return "UNKNOWN";
                if (value <= target)
                        return "GOOD";
                if (value <= target * 1.5)
                        return "WARNING";
                return "CRITICAL";
        }
}
