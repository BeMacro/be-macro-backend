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

/**
 * Widget provider for Pull Request Summary Scorecard.
 * Shows the total impact score generated from Pull Requests in the selected period.
 *
 * Similar to SummaryScorecardWidgetProvider but aggregates at PR level.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class PrSummaryScorecardWidgetProvider extends AbstractGitWidgetProvider<ScorecardWidgetData> {

    private final PrMetricsCalculator prMetricsCalculator;

    public PrSummaryScorecardWidgetProvider(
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
        return GitWidgetType.PR_SUMMARY_SCORECARD;
    }

    @Override
    public ScorecardWidgetData getData(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        double totalImpactScore = 0;

        for (PullRequest pr : prs) {
            PrMetricsCalculator.PrWorkTypeMetrics metrics =
                    prMetricsCalculator.calculate(pr, settings);
            WorkTypeBreakdown breakdown = metrics.workTypeBreakdown();
            totalImpactScore += calculateContributionScore(breakdown, settings);
        }

        ComparisonValue comparison = ComparisonValue.builder()
                .current(totalImpactScore)
                .previous(0.0)
                .changePercentage(0.0)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix(" pts")
                .description("Total PR Impact Score generated in this period")
                .build();
    }

    private double calculateContributionScore(WorkTypeBreakdown breakdown, DevelopmentAnalysisSettingsSnapshot settings) {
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
        List<PullRequest> prs = fetchPullRequests(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        return buildPrDetailTable(prs, request, List.of(
                col("number", "#"), col("title", "Title"), col("author", "Author"),
                col("state", "State"), col("createdAt", "Created"),
                col("cycleTimeHours", "Cycle Time (h)"), col("impactScore", "Impact Score")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            PrMetricsCalculator.PrWorkTypeMetrics metrics = prMetricsCalculator.calculate(pr, settings);
            WorkTypeBreakdown breakdown = metrics.workTypeBreakdown();
            row.put("cycleTimeHours", pr.hasComputedMetrics()
                    ? pr.getComputedMetrics().timeToMergeHours() : null);
            row.put("impactScore", Math.round(calculateContributionScore(breakdown, settings)));
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.PR_SUMMARY_SCORECARD.getTitle())
                .description(GitWidgetType.PR_SUMMARY_SCORECARD.getDescription())
                .build();
    }
}
