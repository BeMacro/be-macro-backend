package com.bemacro.git.application.service.widget.prs;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.dto.CycleTimeChartData;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.metrics.CycleTimeBreakdown;
import com.bemacro.git.domain.valueobject.constants.PullRequestState;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import com.bemacro.git.domain.valueobject.constants.PrColumnKey;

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
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.PR_CYCLE_TIME_CHART;
    }

    @Override
    public CycleTimeChartData getData(WidgetRequest request) {
        return executeSafely(request, () -> {
            List<PullRequest> mergedPrs = fetchPullRequestsByState(request, PullRequestState.MERGED).stream()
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
            List<Double> pickupHours = extractCycleTimeMetric(mergedPrs, CycleTimeBreakdown::pickupHours);
            List<Double> reviewHours = extractCycleTimeMetric(mergedPrs, CycleTimeBreakdown::reviewHours);
            List<Double> mergeHours = extractCycleTimeMetric(mergedPrs, CycleTimeBreakdown::mergeHours);
            List<Double> totalHours = extractCycleTimeMetric(mergedPrs, CycleTimeBreakdown::totalHours);

            // Calculate averages
            double avgPickup = stats.calculateMean(pickupHours);
            double avgReview = stats.calculateMean(reviewHours);
            double avgMerge = stats.calculateMean(mergeHours);
            double avgTotal = stats.calculateMean(totalHours);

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
        }, () -> CycleTimeChartData.builder()
                .prCount(0)
                .healthStatus("UNKNOWN")
                .eliteBenchmarkHours(ELITE_BENCHMARK_HOURS)
                .goodBenchmarkHours(GOOD_BENCHMARK_HOURS)
                .build());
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
        List<PullRequest> prs = fetchPullRequestsByState(request, PullRequestState.MERGED).stream()
                .filter(PullRequest::hasComputedMetrics)
                .toList();

        return buildPrDetailTable(new ArrayList<>(prs), request, List.of(
                PrColumnKey.NUMBER.toColumnDef(), PrColumnKey.TITLE.toColumnDef(), CommitColumnKey.AUTHOR.toColumnDef(),
                PrColumnKey.PICKUP_HOURS.toColumnDef(), PrColumnKey.REVIEW_HOURS.toColumnDef(),
                PrColumnKey.MERGE_HOURS.toColumnDef(), PrColumnKey.TOTAL_HOURS.toColumnDef()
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

}
