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
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Provider for First Time Pass Rate widget.
 * Calculates the percentage of PRs merged without any CHANGES_REQUESTED review.
 */
@Slf4j
@Component
public class FirstTimePassRateWidgetProvider extends AbstractGitWidgetProvider<ScorecardWidgetData> {

    public FirstTimePassRateWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.FIRST_TIME_PASS_RATE;
    }

    @Override
    public ScorecardWidgetData getData(WidgetRequest request) {
        return executeSafely(request, () -> {
            List<PullRequest> allPrs = fetchPullRequests(request);

            List<PullRequest> prsWithReviews = allPrs.stream()
                    .filter(pr -> CollectionUtils.isNotEmpty(pr.getReviews()))
                    .toList();

            if (prsWithReviews.isEmpty()) {
                return buildEmptyScorecard();
            }

            long firstPassCount = prsWithReviews.stream()
                    .filter(PullRequest::isFirstPassApproval)
                    .count();

            double firstTimePassRate = (firstPassCount * 100.0) / prsWithReviews.size();
            double roundedRate = Math.round(firstTimePassRate * 10) / 10.0;

            ComparisonValue comparison = ComparisonValue.builder()
                    .current(roundedRate)
                    .previous(0.0)
                    .changePercentage(0.0)
                    .direction(TrendDirection.STABLE)
                    .build();

            return ScorecardWidgetData.builder()
                    .value(comparison)
                    .suffix("%")
                    .description("PRs merged without changes requested")
                    .build();
        }, () -> buildEmptyScorecard());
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
                .suffix("%")
                .description("PRs merged without changes requested")
                .build();
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<PullRequest> prsWithReviews = fetchPullRequests(request).stream()
                .filter(pr -> CollectionUtils.isNotEmpty(pr.getReviews()))
                .toList();

        return buildPrDetailTable(prsWithReviews, request, List.of(
                PrColumnKey.NUMBER.toColumnDef(), PrColumnKey.TITLE.toColumnDef(),
                PrColumnKey.AUTHOR.toColumnDef(), PrColumnKey.FIRST_PASS.toColumnDef(),
                PrColumnKey.REVIEW_ROUNDS.toColumnDef(), PrColumnKey.STATE.toColumnDef()
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            row.put(PrColumnKey.FIRST_PASS.getKey(), pr.isFirstPassApproval());
            row.put(PrColumnKey.REVIEW_ROUNDS.getKey(), pr.countReviewRounds());
            return row;
        });
    }
}
