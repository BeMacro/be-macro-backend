package com.bemacro.git.application.service.widget.prs;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.constants.PrColumnKey;
import com.bemacro.git.domain.valueobject.constants.PullRequestState;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Provider for PR Throughput widget.
 * Calculates merged PRs per developer per week as a velocity indicator.
 */
@Slf4j
@Component
public class PrThroughputWidgetProvider extends AbstractGitWidgetProvider<ScorecardWidgetData> {

    private static final double DAYS_PER_WEEK = 7.0;

    public PrThroughputWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.PR_THROUGHPUT;
    }

    @Override
    public ScorecardWidgetData getData(WidgetRequest request) {
        return executeSafely(request, () -> {
            List<PullRequest> allPrs = fetchPullRequests(request);

            List<PullRequest> mergedPrs = allPrs.stream()
                    .filter(pr -> pr.getState() == PullRequestState.MERGED)
                    .toList();

            if (mergedPrs.isEmpty()) {
                return buildEmptyScorecard();
            }

            int mergedCount = mergedPrs.size();

            long uniqueAuthorCount = mergedPrs.stream()
                    .filter(pr -> pr.getAuthor() != null)
                    .map(pr -> pr.getAuthor().email().toLowerCase())
                    .distinct()
                    .count();

            if (uniqueAuthorCount == 0) {
                return buildEmptyScorecard();
            }

            double weeks = calculateWeeks(request, mergedPrs);
            if (weeks <= 0) {
                weeks = 1.0;
            }

            double throughput = mergedCount / (double) uniqueAuthorCount / weeks;
            double roundedThroughput = Math.round(throughput * 10) / 10.0;

            ComparisonValue comparison = ComparisonValue.builder()
                    .current(roundedThroughput)
                    .previous(0.0)
                    .changePercentage(0.0)
                    .direction(TrendDirection.STABLE)
                    .build();

            return ScorecardWidgetData.builder()
                    .value(comparison)
                    .suffix(" PRs/dev/week")
                    .description("Average merged PRs per developer per week")
                    .build();
        }, () -> buildEmptyScorecard());
    }

    private double calculateWeeks(WidgetRequest request, List<PullRequest> mergedPrs) {
        if (request.getDateRange() != null
                && request.getDateRange().getStartDate() != null
                && request.getDateRange().getEndDate() != null) {
            long daysBetween = ChronoUnit.DAYS.between(
                    request.getDateRange().getStartDate(),
                    request.getDateRange().getEndDate());
            return Math.max(daysBetween / DAYS_PER_WEEK, 1.0);
        }

        // Fallback: calculate from earliest to latest mergedAt
        Optional<Instant> earliest = mergedPrs.stream()
                .map(PullRequest::getMergedAt)
                .filter(Objects::nonNull)
                .min(Instant::compareTo);

        Optional<Instant> latest = mergedPrs.stream()
                .map(PullRequest::getMergedAt)
                .filter(Objects::nonNull)
                .max(Instant::compareTo);

        if (earliest.isPresent() && latest.isPresent()) {
            long daysBetween = ChronoUnit.DAYS.between(earliest.get(), latest.get());
            return Math.max(daysBetween / DAYS_PER_WEEK, 1.0);
        }

        return 1.0;
    }

    private ScorecardWidgetData buildEmptyScorecard() {
        ComparisonValue comparison = ComparisonValue.builder()
                .current(0.0)
                .previous(0.0)
                .changePercentage(0.0)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix(" PRs/dev/week")
                .description("Average merged PRs per developer per week")
                .build();
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<PullRequest> mergedPrs = fetchPullRequests(request).stream()
                .filter(pr -> pr.getState() == PullRequestState.MERGED)
                .toList();

        return buildPrDetailTable(mergedPrs, request, List.of(
                PrColumnKey.NUMBER.toColumnDef(), PrColumnKey.TITLE.toColumnDef(),
                PrColumnKey.AUTHOR.toColumnDef(), PrColumnKey.MERGED_AT.toColumnDef()
        ), this::prToRow);
    }
}
