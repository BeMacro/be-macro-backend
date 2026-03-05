package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.PrMetricsCalculator;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class PrOverviewWidgetProvider extends AbstractGitWidgetProvider<ScorecardWidgetData> {

    private final PrMetricsCalculator prMetricsCalculator;

    public PrOverviewWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            PrMetricsCalculator prMetricsCalculator) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
        this.prMetricsCalculator = prMetricsCalculator;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_PR_OVERVIEW;
    }

    @Override
    public ScorecardWidgetData getData(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        long mergedCount = prs.stream()
                .filter(pr -> pr.getState() == PullRequestState.MERGED)
                .count();

        // Calculate total impact score from merged PRs
        double totalImpactScore = prs.stream()
                .filter(pr -> pr.getState() == PullRequestState.MERGED)
                .mapToDouble(pr -> {
                    PrMetricsCalculator.PrWorkTypeMetrics metrics =
                            prMetricsCalculator.calculate(pr, settings);
                    WorkTypeBreakdown breakdown = metrics.workTypeBreakdown();
                    return calculateContributionScore(breakdown, settings);
                })
                .sum();

        // TODO: Comparison with previous period would require fetching previous data
        // For now, returning current value.

        ComparisonValue comparison = ComparisonValue.builder()
                .current(totalImpactScore)
                .previous(0.0)
                .changePercentage(0.0)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix(" pts")
                .description(String.format("Total Impact from %d Merged PRs", mergedCount))
                .build();
    }

    private double calculateContributionScore(WorkTypeBreakdown breakdown, com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot settings) {
        return (breakdown.newWorkLines() * settings.newWorkMultiplier())
                + (breakdown.refactorLines() * settings.refactorMultiplier())
                + (breakdown.churnLines() * settings.churnMultiplier())
                + (breakdown.helpOthersLines() * settings.helpOthersMultiplier());
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request).stream()
                .filter(pr -> pr.getState() == PullRequestState.MERGED)
                .toList();

        return buildPrDetailTable(prs, request, List.of(
                col("number", "#"), col("title", "Title"), col("author", "Author"),
                col("state", "State"), col("createdAt", "Created"),
                col("mergedAt", "Merged"), col("cycleTimeHours", "Cycle Time (h)")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            row.put("cycleTimeHours", pr.hasComputedMetrics()
                    ? pr.getComputedMetrics().timeToMergeHours() : null);
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.GIT_PR_OVERVIEW.getTitle())
                .description(GitWidgetType.GIT_PR_OVERVIEW.getDescription())
                .build();
    }
}
