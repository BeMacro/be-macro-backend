package com.bemacro.git.application.service.widget.commits;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.CommitMetricsCalculator;
import com.bemacro.git.application.service.CommitMetricsCalculator.GitWorkTypeMetrics;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;
import com.bemacro.git.domain.valueobject.constants.PrColumnKey;

@Slf4j
@Component
public class SummaryScorecardWidgetProvider extends AbstractGitWidgetProvider<ScorecardWidgetData> {

    private final CommitMetricsCalculator commitMetricsCalculator;

    public SummaryScorecardWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            CommitMetricsCalculator commitMetricsCalculator,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
        this.commitMetricsCalculator = commitMetricsCalculator;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_SUMMARY_SCORECARD;
    }

    @Override
    public ScorecardWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        double totalImpactScore = 0;

        for (Commit commit : commits) {
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
            WorkTypeBreakdown breakdown = metrics.toWorkTypeBreakdown();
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
                .description("Total Impact Score generated in this period")
                .build();
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        return buildCommitDetailTable(commits, request, List.of(
                CommitColumnKey.SHORT_SHA.toColumnDef(), CommitColumnKey.MESSAGE.toColumnDef(), CommitColumnKey.AUTHOR.toColumnDef(),
                CommitColumnKey.DATE.toColumnDef(), CommitColumnKey.ADDITIONS.toColumnDef(),
                CommitColumnKey.DELETIONS.toColumnDef(), PrColumnKey.FILES_CHANGED.toColumnDef(),
                PrColumnKey.IMPACT_SCORE.toColumnDef()
        ), commit -> {
            Map<String, Object> row = commitToRow(commit);
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
            WorkTypeBreakdown breakdown = metrics.toWorkTypeBreakdown();
            row.put("impactScore", Math.round(calculateContributionScore(breakdown, settings)));
            return row;
        });
    }

}
