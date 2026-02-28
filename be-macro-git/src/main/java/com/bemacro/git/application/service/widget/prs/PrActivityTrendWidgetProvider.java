package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.application.service.widget.prs.dto.PrActivityTrendData;
import com.bemacro.git.application.service.widget.prs.dto.PrActivityTrendData.ActivityDataPoint;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import com.bemacro.widget.design.WidgetStyleFactory;
import com.bemacro.widget.domain.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Provider for PR Activity Trend widget.
 * Shows trend of PRs opened, merged, and closed over time.
 */
@Slf4j
@Component
public class PrActivityTrendWidgetProvider extends AbstractGitWidgetProvider<PrActivityTrendData> {

    private static final int WEEKLY_THRESHOLD_DAYS = 14; // Use weekly grouping if period > 14 days
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("MMM d");
    private static final DateTimeFormatter WEEK_FORMATTER = DateTimeFormatter.ofPattern("MMM d");

    public PrActivityTrendWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.PR_ACTIVITY_TREND;
    }

    @Override
    public PrActivityTrendData getData(WidgetRequest request) {
        try {
            List<PullRequest> allPrs = fetchPullRequests(request);

            if (allPrs.isEmpty()) {
                return PrActivityTrendData.builder()
                        .dataPoints(List.of())
                        .totalOpened(0)
                        .totalMerged(0)
                        .totalClosed(0)
                        .granularity("DAILY")
                        .build();
            }

            // Determine date range
            LocalDate startDate = request.getDateRange().getStartDate();
            LocalDate endDate = request.getDateRange().getEndDate();
            long daysBetween = ChronoUnit.DAYS.between(startDate, endDate);
            boolean useWeekly = daysBetween > WEEKLY_THRESHOLD_DAYS;
            String granularity = useWeekly ? "WEEKLY" : "DAILY";

            // Group PRs by period
            List<ActivityDataPoint> dataPoints = useWeekly
                    ? buildWeeklyDataPoints(allPrs, startDate, endDate)
                    : buildDailyDataPoints(allPrs, startDate, endDate);

            // Calculate totals
            int totalOpened = dataPoints.stream().mapToInt(ActivityDataPoint::getOpened).sum();
            int totalMerged = dataPoints.stream().mapToInt(ActivityDataPoint::getMerged).sum();
            int totalClosed = dataPoints.stream().mapToInt(ActivityDataPoint::getClosed).sum();

            // Calculate averages
            int periodCount = dataPoints.size();
            double avgOpened = periodCount > 0 ? (double) totalOpened / periodCount : 0;
            double avgMerged = periodCount > 0 ? (double) totalMerged / periodCount : 0;
            double avgClosed = periodCount > 0 ? (double) totalClosed / periodCount : 0;

            return PrActivityTrendData.builder()
                    .dataPoints(dataPoints)
                    .totalOpened(totalOpened)
                    .totalMerged(totalMerged)
                    .totalClosed(totalClosed)
                    .avgOpenedPerPeriod(roundToOneDecimal(avgOpened))
                    .avgMergedPerPeriod(roundToOneDecimal(avgMerged))
                    .avgClosedPerPeriod(roundToOneDecimal(avgClosed))
                    .mergedTrend(TrendDirection.STABLE)
                    .granularity(granularity)
                    .build();
        } catch (Exception e) {
            log.error("Error building PR Activity Trend widget for analysis {}", request.getAnalysisId(), e);
            return PrActivityTrendData.builder()
                    .dataPoints(List.of())
                    .totalOpened(0)
                    .totalMerged(0)
                    .totalClosed(0)
                    .granularity("DAILY")
                    .build();
        }
    }

    private List<ActivityDataPoint> buildDailyDataPoints(List<PullRequest> prs, LocalDate startDate, LocalDate endDate) {
        List<ActivityDataPoint> dataPoints = new ArrayList<>();

        // Create a map for each date
        Map<LocalDate, int[]> countsByDate = new LinkedHashMap<>();
        LocalDate current = startDate;
        while (!current.isAfter(endDate)) {
            countsByDate.put(current, new int[3]); // [opened, merged, closed]
            current = current.plusDays(1);
        }

        // Count PRs by date
        for (PullRequest pr : prs) {
            // Opened
            if (pr.getCreatedAt() != null) {
                LocalDate createdDate = pr.getCreatedAt().atZone(ZoneId.systemDefault()).toLocalDate();
                if (countsByDate.containsKey(createdDate)) {
                    countsByDate.get(createdDate)[0]++;
                }
            }

            // Merged
            if (pr.getState() == PullRequestState.MERGED && pr.getMergedAt() != null) {
                LocalDate mergedDate = pr.getMergedAt().atZone(ZoneId.systemDefault()).toLocalDate();
                if (countsByDate.containsKey(mergedDate)) {
                    countsByDate.get(mergedDate)[1]++;
                }
            }

            // Closed (non-merged)
            if (pr.getState() == PullRequestState.CLOSED && pr.getClosedAt() != null) {
                LocalDate closedDate = pr.getClosedAt().atZone(ZoneId.systemDefault()).toLocalDate();
                if (countsByDate.containsKey(closedDate)) {
                    countsByDate.get(closedDate)[2]++;
                }
            }
        }

        // Build data points
        for (Map.Entry<LocalDate, int[]> entry : countsByDate.entrySet()) {
            LocalDate date = entry.getKey();
            int[] counts = entry.getValue();
            dataPoints.add(ActivityDataPoint.builder()
                    .periodLabel(date.format(DAY_FORMATTER))
                    .periodStart(date.toString())
                    .opened(counts[0])
                    .merged(counts[1])
                    .closed(counts[2])
                    .build());
        }

        return dataPoints;
    }

    private List<ActivityDataPoint> buildWeeklyDataPoints(List<PullRequest> prs, LocalDate startDate, LocalDate endDate) {
        List<ActivityDataPoint> dataPoints = new ArrayList<>();
        WeekFields weekFields = WeekFields.of(Locale.getDefault());

        // Group by week
        Map<LocalDate, int[]> countsByWeek = new LinkedHashMap<>();

        // Find start of first week (Monday)
        LocalDate weekStart = startDate.with(weekFields.dayOfWeek(), 1);
        while (!weekStart.isAfter(endDate)) {
            countsByWeek.put(weekStart, new int[3]); // [opened, merged, closed]
            weekStart = weekStart.plusWeeks(1);
        }

        // Count PRs by week
        for (PullRequest pr : prs) {
            // Opened
            if (pr.getCreatedAt() != null) {
                LocalDate createdDate = pr.getCreatedAt().atZone(ZoneId.systemDefault()).toLocalDate();
                LocalDate createdWeek = createdDate.with(weekFields.dayOfWeek(), 1);
                if (countsByWeek.containsKey(createdWeek)) {
                    countsByWeek.get(createdWeek)[0]++;
                }
            }

            // Merged
            if (pr.getState() == PullRequestState.MERGED && pr.getMergedAt() != null) {
                LocalDate mergedDate = pr.getMergedAt().atZone(ZoneId.systemDefault()).toLocalDate();
                LocalDate mergedWeek = mergedDate.with(weekFields.dayOfWeek(), 1);
                if (countsByWeek.containsKey(mergedWeek)) {
                    countsByWeek.get(mergedWeek)[1]++;
                }
            }

            // Closed (non-merged)
            if (pr.getState() == PullRequestState.CLOSED && pr.getClosedAt() != null) {
                LocalDate closedDate = pr.getClosedAt().atZone(ZoneId.systemDefault()).toLocalDate();
                LocalDate closedWeek = closedDate.with(weekFields.dayOfWeek(), 1);
                if (countsByWeek.containsKey(closedWeek)) {
                    countsByWeek.get(closedWeek)[2]++;
                }
            }
        }

        // Build data points
        int weekNum = 1;
        for (Map.Entry<LocalDate, int[]> entry : countsByWeek.entrySet()) {
            LocalDate week = entry.getKey();
            int[] counts = entry.getValue();
            dataPoints.add(ActivityDataPoint.builder()
                    .periodLabel("W" + weekNum + " (" + week.format(WEEK_FORMATTER) + ")")
                    .periodStart(week.toString())
                    .opened(counts[0])
                    .merged(counts[1])
                    .closed(counts[2])
                    .build());
            weekNum++;
        }

        return dataPoints;
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request);

        return buildPrDetailTable(prs, request, List.of(
                col("number", "#"), col("title", "Title"), col("author", "Author"),
                col("state", "State"), col("createdAt", "Created"),
                col("mergedAt", "Merged")
        ), this::prToRow);
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.PR_ACTIVITY_TREND.getTitle())
                .description(GitWidgetType.PR_ACTIVITY_TREND.getDescription())
                .visualizationType("LINE_CHART")
                .styleConfig(WidgetStyleFactory.prActivityTrendStyle())
                .build();
    }
}
