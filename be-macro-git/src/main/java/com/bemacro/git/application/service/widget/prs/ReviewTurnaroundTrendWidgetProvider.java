package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.prs.dto.ReviewTurnaroundTrendData;
import com.bemacro.git.application.service.widget.prs.dto.ReviewTurnaroundTrendData.TurnaroundDataPoint;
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

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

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
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.REVIEW_TURNAROUND_TREND;
    }

    @Override
    public ReviewTurnaroundTrendData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            // Filter to merged PRs with computed metrics (they have cycle time data)
            List<PullRequest> mergedPrs = allPrs.stream()
                    .filter(pr -> pr.getState() == PullRequestState.MERGED)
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
            LocalDate startDate = request.getDateRange().getStartDate();
            LocalDate endDate = request.getDateRange().getEndDate();
            long daysBetween = ChronoUnit.DAYS.between(startDate, endDate);
            boolean useWeekly = daysBetween > WEEKLY_THRESHOLD_DAYS;
            String granularity = useWeekly ? "WEEKLY" : "DAILY";

            // Build data points
            List<TurnaroundDataPoint> dataPoints = useWeekly
                    ? buildWeeklyDataPoints(mergedPrs, startDate, endDate)
                    : buildDailyDataPoints(mergedPrs, startDate, endDate);

            // Calculate overall averages
            List<Double> allPickupHours = extractPickupHours(mergedPrs);
            List<Double> allReviewHours = extractReviewHours(mergedPrs);

            double overallAvgPickup = average(allPickupHours);
            double overallAvgReview = average(allReviewHours);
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
        } catch (Exception e) {
            log.error("Error building Review Turnaround Trend widget for analysis {}", request.getAnalysisId(), e);
            return ReviewTurnaroundTrendData.builder()
                    .dataPoints(List.of())
                    .totalPrs(0)
                    .benchmarkPickupHours(BENCHMARK_PICKUP_HOURS)
                    .benchmarkReviewHours(BENCHMARK_REVIEW_HOURS)
                    .granularity("DAILY")
                    .build();
        }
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

            double avgPickup = average(extractPickupHours(dayPrs));
            double avgReview = average(extractReviewHours(dayPrs));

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

            double avgPickup = average(extractPickupHours(weekPrs));
            double avgReview = average(extractReviewHours(weekPrs));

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

    private double average(List<Double> values) {
        if (values.isEmpty()) return 0.0;
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    private Double percentile(List<Double> values, int percentile) {
        if (values.isEmpty()) return null;
        List<Double> sorted = values.stream().sorted().toList();
        int index = (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1;
        index = Math.max(0, Math.min(index, sorted.size() - 1));
        return sorted.get(index);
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

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private Double roundToOneDecimal(Double value) {
        if (value == null) return null;
        return Math.round(value * 10) / 10.0;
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
                col("number", "#"), col("title", "Title"), col("author", "Author"),
                col("createdAt", "Created"), col("pickupHours", "Pickup (h)"),
                col("reviewHours", "Review (h)")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            CycleTimeBreakdown ct = pr.getComputedMetrics().cycleTimeBreakdown();
            row.put("pickupHours", ct.pickupHours() != null ? roundToOneDecimal(ct.pickupHours()) : null);
            row.put("reviewHours", ct.reviewHours() != null ? roundToOneDecimal(ct.reviewHours()) : null);
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.REVIEW_TURNAROUND_TREND.getTitle())
                .description(GitWidgetType.REVIEW_TURNAROUND_TREND.getDescription())
                .visualizationType("LINE_CHART")
                .styleConfig(WidgetStyleFactory.reviewTurnaroundTrendStyle())
                .build();
    }
}
