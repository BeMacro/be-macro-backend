package com.bemacro.git.application.service.widget.prs;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.dto.ReviewTurnaroundTrendData;
import com.bemacro.git.application.dto.ReviewTurnaroundTrendData.TurnaroundDataPoint;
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

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;
import com.bemacro.git.domain.valueobject.constants.PrColumnKey;

/**
 * Provider for Review Turnaround Trend widget.
 * Shows trend of pickup time and review time over the selected period.
 */
@Slf4j
@Component
public class ReviewTurnaroundTrendWidgetProvider extends AbstractGitWidgetProvider<ReviewTurnaroundTrendData> {

    private static final double BENCHMARK_PICKUP_HOURS = 8.0;   // Elite: < 8h
    private static final double BENCHMARK_REVIEW_HOURS = 24.0;  // Elite: < 24h
    private static final int WEEKLY_THRESHOLD_DAYS = 14;
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("MMM d");

    public ReviewTurnaroundTrendWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.REVIEW_TURNAROUND_TREND;
    }

    @Override
    public ReviewTurnaroundTrendData getData(WidgetRequest request) {
        return executeSafely(request, () -> {
            List<PullRequest> mergedPrs = fetchPullRequestsByState(request, PullRequestState.MERGED).stream()
                    .filter(PullRequest::hasComputedMetrics)
                    .filter(pr -> pr.getComputedMetrics().cycleTimeBreakdown() != null)
                    .toList();

            if (mergedPrs.isEmpty()) {
                return ReviewTurnaroundTrendData.builder()
                        .dataPoints(List.of())
                        .totalPrs(0)
                        .benchmarkPickupHours(BENCHMARK_PICKUP_HOURS)
                        .benchmarkReviewHours(BENCHMARK_REVIEW_HOURS)
                        .granularity("DAILY")
                        .build();
            }

            // Determine granularity
            LocalDate startDate = request.getDateRange() != null && request.getDateRange().getStartDate() != null
                    ? request.getDateRange().getStartDate() : LocalDate.now().minusDays(30);
            LocalDate endDate = request.getDateRange() != null && request.getDateRange().getEndDate() != null
                    ? request.getDateRange().getEndDate() : LocalDate.now();
            long daysBetween = ChronoUnit.DAYS.between(startDate, endDate);
            boolean useWeekly = daysBetween > WEEKLY_THRESHOLD_DAYS;
            String granularity = useWeekly ? "WEEKLY" : "DAILY";

            // Build data points
            List<TurnaroundDataPoint> dataPoints = useWeekly
                    ? buildWeeklyDataPoints(mergedPrs, startDate, endDate)
                    : buildDailyDataPoints(mergedPrs, startDate, endDate);

            // Calculate overall averages
            List<Double> allPickupHours = extractCycleTimeMetric(mergedPrs, CycleTimeBreakdown::pickupHours);
            List<Double> allReviewHours = extractCycleTimeMetric(mergedPrs, CycleTimeBreakdown::reviewHours);

            double overallAvgPickup = stats.calculateMean(allPickupHours);
            double overallAvgReview = stats.calculateMean(allReviewHours);
            double overallAvgTotal = overallAvgPickup + overallAvgReview;

            // Calculate P90
            Double p90Pickup = percentile(allPickupHours, 90);
            Double p90Review = percentile(allReviewHours, 90);

            // Determine trends (comparing first half vs second half)
            TrendDirection pickupTrend = calculateTrend(dataPoints, true);
            TrendDirection reviewTrend = calculateTrend(dataPoints, false);

            return ReviewTurnaroundTrendData.builder()
                    .dataPoints(dataPoints)
                    .overallAvgPickupHours(roundToOneDecimal(overallAvgPickup))
                    .overallAvgReviewHours(roundToOneDecimal(overallAvgReview))
                    .overallAvgTotalHours(roundToOneDecimal(overallAvgTotal))
                    .p90PickupHours(roundToOneDecimal(p90Pickup))
                    .p90ReviewHours(roundToOneDecimal(p90Review))
                    .pickupTrend(pickupTrend)
                    .reviewTrend(reviewTrend)
                    .benchmarkPickupHours(BENCHMARK_PICKUP_HOURS)
                    .benchmarkReviewHours(BENCHMARK_REVIEW_HOURS)
                    .granularity(granularity)
                    .totalPrs(mergedPrs.size())
                    .build();
        }, () -> ReviewTurnaroundTrendData.builder()
                .dataPoints(List.of())
                .totalPrs(0)
                .benchmarkPickupHours(BENCHMARK_PICKUP_HOURS)
                .benchmarkReviewHours(BENCHMARK_REVIEW_HOURS)
                .granularity("DAILY")
                .build());
    }

    private List<TurnaroundDataPoint> buildDailyDataPoints(List<PullRequest> prs, LocalDate startDate, LocalDate endDate) {
        // Group PRs by merged date
        Map<LocalDate, List<PullRequest>> prsByDate = prs.stream()
                .filter(pr -> pr.getMergedAt() != null)
                .collect(Collectors.groupingBy(pr ->
                        pr.getMergedAt().atZone(ZoneId.systemDefault()).toLocalDate()));

        List<TurnaroundDataPoint> dataPoints = new ArrayList<>();
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            List<PullRequest> dayPrs = prsByDate.getOrDefault(current, List.of());

            double avgPickup = stats.calculateMean(extractCycleTimeMetric(dayPrs, CycleTimeBreakdown::pickupHours));
            double avgReview = stats.calculateMean(extractCycleTimeMetric(dayPrs, CycleTimeBreakdown::reviewHours));

            dataPoints.add(TurnaroundDataPoint.builder()
                    .periodLabel(current.format(DAY_FORMATTER))
                    .periodStart(current.toString())
                    .avgPickupHours(roundToOneDecimal(avgPickup))
                    .avgReviewHours(roundToOneDecimal(avgReview))
                    .prCount(dayPrs.size())
                    .build());

            current = current.plusDays(1);
        }

        return dataPoints;
    }

    private List<TurnaroundDataPoint> buildWeeklyDataPoints(List<PullRequest> prs, LocalDate startDate, LocalDate endDate) {
        WeekFields weekFields = WeekFields.of(Locale.getDefault());

        // Group PRs by week
        Map<LocalDate, List<PullRequest>> prsByWeek = prs.stream()
                .filter(pr -> pr.getMergedAt() != null)
                .collect(Collectors.groupingBy(pr -> {
                    LocalDate mergedDate = pr.getMergedAt().atZone(ZoneId.systemDefault()).toLocalDate();
                    return mergedDate.with(weekFields.dayOfWeek(), 1);
                }));

        List<TurnaroundDataPoint> dataPoints = new ArrayList<>();
        LocalDate weekStart = startDate.with(weekFields.dayOfWeek(), 1);
        int weekNum = 1;

        while (!weekStart.isAfter(endDate)) {
            List<PullRequest> weekPrs = prsByWeek.getOrDefault(weekStart, List.of());

            double avgPickup = stats.calculateMean(extractCycleTimeMetric(weekPrs, CycleTimeBreakdown::pickupHours));
            double avgReview = stats.calculateMean(extractCycleTimeMetric(weekPrs, CycleTimeBreakdown::reviewHours));

            dataPoints.add(TurnaroundDataPoint.builder()
                    .periodLabel("W" + weekNum)
                    .periodStart(weekStart.toString())
                    .avgPickupHours(roundToOneDecimal(avgPickup))
                    .avgReviewHours(roundToOneDecimal(avgReview))
                    .prCount(weekPrs.size())
                    .build());

            weekStart = weekStart.plusWeeks(1);
            weekNum++;
        }

        return dataPoints;
    }

    private TrendDirection calculateTrend(List<TurnaroundDataPoint> dataPoints, boolean isPickup) {
        if (dataPoints.size() < 2) return TrendDirection.STABLE;

        // Compare first half average vs second half average
        int mid = dataPoints.size() / 2;
        List<TurnaroundDataPoint> firstHalf = dataPoints.subList(0, mid);
        List<TurnaroundDataPoint> secondHalf = dataPoints.subList(mid, dataPoints.size());

        double firstHalfAvg = firstHalf.stream()
                .mapToDouble(dp -> isPickup ? dp.getAvgPickupHours() : dp.getAvgReviewHours())
                .filter(v -> v > 0)
                .average()
                .orElse(0);

        double secondHalfAvg = secondHalf.stream()
                .mapToDouble(dp -> isPickup ? dp.getAvgPickupHours() : dp.getAvgReviewHours())
                .filter(v -> v > 0)
                .average()
                .orElse(0);

        if (firstHalfAvg == 0 || secondHalfAvg == 0) return TrendDirection.STABLE;

        double changePercent = ((secondHalfAvg - firstHalfAvg) / firstHalfAvg) * 100;

        // For turnaround times, decreasing is good (IMPROVING)
        if (changePercent < -10) return TrendDirection.DECREASED;  // Improving (getting faster)
        if (changePercent > 10) return TrendDirection.INCREASED;   // Declining (getting slower)
        return TrendDirection.STABLE;
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request).stream()
                .filter(PullRequest::hasComputedMetrics)
                .filter(pr -> pr.getComputedMetrics().cycleTimeBreakdown() != null)
                .toList();

        return buildPrDetailTable(new ArrayList<>(prs), request, List.of(
                PrColumnKey.NUMBER.toColumnDef(), PrColumnKey.TITLE.toColumnDef(), CommitColumnKey.AUTHOR.toColumnDef(),
                PrColumnKey.CREATED_AT.toColumnDef(), PrColumnKey.PICKUP_HOURS.toColumnDef(),
                PrColumnKey.REVIEW_HOURS.toColumnDef()
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            CycleTimeBreakdown ct = pr.getComputedMetrics().cycleTimeBreakdown();
            row.put("pickupHours", ct.pickupHours() != null ? roundToOneDecimal(ct.pickupHours()) : null);
            row.put("reviewHours", ct.reviewHours() != null ? roundToOneDecimal(ct.reviewHours()) : null);
            return row;
        });
    }

}
