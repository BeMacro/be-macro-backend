package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.prs.dto.CycleTimeChartData;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.metrics.CycleTimeBreakdown;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import com.bemacro.widget.design.WidgetStyleFactory;
import com.bemacro.widget.domain.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Provider for Cycle Time Chart widget.
 * Shows average time spent in each phase: Pickup, Review, Merge.
 */
@Slf4j
@Component
public class CycleTimeChartWidgetProvider extends AbstractGitWidgetProvider<CycleTimeChartData> {

    private static final double ELITE_BENCHMARK_HOURS = 26.0;  // Industry elite: < 26 hours
    private static final double GOOD_BENCHMARK_HOURS = 72.0;   // Industry good: < 72 hours

    public CycleTimeChartWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.PR_CYCLE_TIME_CHART;
    }

    @Override
    public CycleTimeChartData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            // Filter to merged PRs only (cycle time is only meaningful for merged PRs)
            List<PullRequest> mergedPrs = allPrs.stream()
                    .filter(pr -> pr.getState() == PullRequestState.MERGED)
                    .filter(PullRequest::hasComputedMetrics)
                    .toList();

            if (mergedPrs.isEmpty()) {
                return CycleTimeChartData.builder()
                        .prCount(0)
                        .healthStatus("UNKNOWN")
                        .eliteBenchmarkHours(ELITE_BENCHMARK_HOURS)
                        .goodBenchmarkHours(GOOD_BENCHMARK_HOURS)
                        .build();
            }

            // Extract cycle times
            List<Double> pickupHours = extractPickupHours(mergedPrs);
            List<Double> reviewHours = extractReviewHours(mergedPrs);
            List<Double> mergeHours = extractMergeHours(mergedPrs);
            List<Double> totalHours = extractTotalHours(mergedPrs);

            // Calculate averages
            double avgPickup = average(pickupHours);
            double avgReview = average(reviewHours);
            double avgMerge = average(mergeHours);
            double avgTotal = average(totalHours);

            // Calculate medians
            Double medianPickup = median(pickupHours);
            Double medianReview = median(reviewHours);
            Double medianMerge = median(mergeHours);
            Double medianTotal = median(totalHours);

            // Calculate P90
            Double p90Pickup = percentile(pickupHours, 90);
            Double p90Review = percentile(reviewHours, 90);
            Double p90Merge = percentile(mergeHours, 90);
            Double p90Total = percentile(totalHours, 90);

            // Calculate phase percentages
            double totalAvg = avgPickup + avgReview + avgMerge;
            double pickupPct = totalAvg > 0 ? (avgPickup / totalAvg) * 100 : 0;
            double reviewPct = totalAvg > 0 ? (avgReview / totalAvg) * 100 : 0;
            double mergePct = totalAvg > 0 ? (avgMerge / totalAvg) * 100 : 0;

            // Determine health status
            String healthStatus = determineHealthStatus(avgTotal);

            return CycleTimeChartData.builder()
                    .prCount(mergedPrs.size())
                    .avgPickupHours(roundToOneDecimal(avgPickup))
                    .avgReviewHours(roundToOneDecimal(avgReview))
                    .avgMergeHours(roundToOneDecimal(avgMerge))
                    .avgTotalHours(roundToOneDecimal(avgTotal))
                    .medianPickupHours(roundToOneDecimal(medianPickup))
                    .medianReviewHours(roundToOneDecimal(medianReview))
                    .medianMergeHours(roundToOneDecimal(medianMerge))
                    .medianTotalHours(roundToOneDecimal(medianTotal))
                    .p90PickupHours(roundToOneDecimal(p90Pickup))
                    .p90ReviewHours(roundToOneDecimal(p90Review))
                    .p90MergeHours(roundToOneDecimal(p90Merge))
                    .p90TotalHours(roundToOneDecimal(p90Total))
                    .pickupPercentage(roundToOneDecimal(pickupPct))
                    .reviewPercentage(roundToOneDecimal(reviewPct))
                    .mergePercentage(roundToOneDecimal(mergePct))
                    .trend(TrendDirection.STABLE)
                    .healthStatus(healthStatus)
                    .eliteBenchmarkHours(ELITE_BENCHMARK_HOURS)
                    .goodBenchmarkHours(GOOD_BENCHMARK_HOURS)
                    .build();
        } catch (Exception e) {
            log.error("Error building Cycle Time Chart widget for analysis {}", request.getAnalysisId(), e);
            return CycleTimeChartData.builder()
                    .prCount(0)
                    .healthStatus("UNKNOWN")
                    .eliteBenchmarkHours(ELITE_BENCHMARK_HOURS)
                    .goodBenchmarkHours(GOOD_BENCHMARK_HOURS)
                    .build();
        }
    }

    private List<Double> extractPickupHours(List<PullRequest> prs) {
        return prs.stream()
                .map(pr -> pr.getComputedMetrics().cycleTimeBreakdown())
                .filter(Objects::nonNull)
                .map(CycleTimeBreakdown::pickupHours)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<Double> extractReviewHours(List<PullRequest> prs) {
        return prs.stream()
                .map(pr -> pr.getComputedMetrics().cycleTimeBreakdown())
                .filter(Objects::nonNull)
                .map(CycleTimeBreakdown::reviewHours)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<Double> extractMergeHours(List<PullRequest> prs) {
        return prs.stream()
                .map(pr -> pr.getComputedMetrics().cycleTimeBreakdown())
                .filter(Objects::nonNull)
                .map(CycleTimeBreakdown::mergeHours)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<Double> extractTotalHours(List<PullRequest> prs) {
        return prs.stream()
                .map(pr -> pr.getComputedMetrics().cycleTimeBreakdown())
                .filter(Objects::nonNull)
                .map(CycleTimeBreakdown::totalHours)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private double average(List<Double> values) {
        if (values.isEmpty()) return 0.0;
        return values.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);
    }

    private Double median(List<Double> values) {
        if (values.isEmpty()) return null;
        List<Double> sorted = values.stream().sorted().collect(Collectors.toList());
        int size = sorted.size();
        if (size % 2 == 0) {
            return (sorted.get(size / 2 - 1) + sorted.get(size / 2)) / 2.0;
        } else {
            return sorted.get(size / 2);
        }
    }

    private Double percentile(List<Double> values, int percentile) {
        if (values.isEmpty()) return null;
        List<Double> sorted = values.stream().sorted().collect(Collectors.toList());
        int index = (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1;
        index = Math.max(0, Math.min(index, sorted.size() - 1));
        return sorted.get(index);
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private Double roundToOneDecimal(Double value) {
        if (value == null) return null;
        return Math.round(value * 10) / 10.0;
    }

    private String determineHealthStatus(double avgTotalHours) {
        // Elite: < 26 hours
        if (avgTotalHours <= ELITE_BENCHMARK_HOURS) {
            return "GOOD";
        }
        // Good: < 72 hours
        if (avgTotalHours <= GOOD_BENCHMARK_HOURS) {
            return "WARNING";
        }
        // Needs work: > 72 hours
        return "CRITICAL";
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request).stream()
                .filter(pr -> pr.getState() == PullRequestState.MERGED)
                .filter(PullRequest::hasComputedMetrics)
                .toList();

        return buildPrDetailTable(new ArrayList<>(prs), request, List.of(
                col("number", "#"), col("title", "Title"), col("author", "Author"),
                col("pickupHours", "Pickup (h)"), col("reviewHours", "Review (h)"),
                col("mergeHours", "Merge (h)"), col("totalHours", "Total (h)")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            CycleTimeBreakdown ct = pr.getComputedMetrics().cycleTimeBreakdown();
            if (ct != null) {
                row.put("pickupHours", ct.pickupHours() != null ? roundToOneDecimal(ct.pickupHours()) : null);
                row.put("reviewHours", ct.reviewHours() != null ? roundToOneDecimal(ct.reviewHours()) : null);
                row.put("mergeHours", ct.mergeHours() != null ? roundToOneDecimal(ct.mergeHours()) : null);
                row.put("totalHours", ct.totalHours() != null ? roundToOneDecimal(ct.totalHours()) : null);
            }
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.PR_CYCLE_TIME_CHART.getTitle())
                .description(GitWidgetType.PR_CYCLE_TIME_CHART.getDescription())
                .visualizationType("BAR_CHART_STACKED")
                .styleConfig(WidgetStyleFactory.cycleTimeChartStyle())
                .build();
    }
}
