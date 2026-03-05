package com.bemacro.git.application.service.widget.commits;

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
import com.bemacro.git.domain.valueobject.constants.ChartDataField;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class ContributionTrendWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private static final String ALIAS_IMPACT_SCORE = "Impact Score";

    private final CommitMetricsCalculator commitMetricsCalculator;

    public ContributionTrendWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            CommitMetricsCalculator commitMetricsCalculator) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
        this.commitMetricsCalculator = commitMetricsCalculator;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_CONTRIBUTION_TREND;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        // Sort by date for trend
        commits.sort(Comparator.comparing(Commit::getAuthorDate));

        List<Map<String, Object>> data = new ArrayList<>();

        for (Commit commit : commits) {
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
            WorkTypeBreakdown breakdown = metrics.toWorkTypeBreakdown();
            double score = calculateContributionScore(breakdown, settings);

            if (score > 0) {
                Map<String, Object> point = new HashMap<>();
                point.put(ChartDataField.DATE.getKey(), commit.getAuthorDate().toString());
                point.put(ChartDataField.VALUE.getKey(), score);
                point.put(ChartDataField.TYPE.getKey(), ALIAS_IMPACT_SCORE);
                point.put(ChartDataField.SHA.getKey(), commit.shortSha());
                point.put(ChartDataField.AUTHOR.getKey(), commit.getAuthor().name());
                data.add(point);
            }
        }

        return ChartWidgetData.builder()
                .data(data)
                .xField(ChartDataField.DATE.getKey())
                .yField(ChartDataField.VALUE.getKey())
                .seriesField(ChartDataField.TYPE.getKey())
                .meta(Map.of(ChartDataField.VALUE.getKey(), Map.of("alias", ALIAS_IMPACT_SCORE)))
                .tooltip(Map.of("showMarkers", false))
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
        List<Commit> commits = fetchCommits(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        return buildCommitDetailTable(commits, request, List.of(
                col("shortSha", "SHA"), col("message", "Message"), col("author", "Author"),
                col("authorDate", "Date"), col("impactScore", "Impact Score"),
                col("additions", "Additions"), col("deletions", "Deletions")
        ), commit -> {
            Map<String, Object> row = commitToRow(commit);
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
            WorkTypeBreakdown breakdown = metrics.toWorkTypeBreakdown();
            row.put("impactScore", Math.round(calculateContributionScore(breakdown, settings)));
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.GIT_CONTRIBUTION_TREND.getTitle())
                .description(GitWidgetType.GIT_CONTRIBUTION_TREND.getDescription())
                .build();
    }
}
