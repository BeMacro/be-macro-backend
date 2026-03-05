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

/**
 * Widget provider for Pull Request Contribution Trend.
 * Shows the trend of value creation (Impact Score) over time based on Pull Requests.
 *
 * Similar to ContributionTrendWidgetProvider but aggregates at PR level.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class PrContributionTrendWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private static final String ALIAS_IMPACT_SCORE = "Impact Score";

    private final PrMetricsCalculator prMetricsCalculator;

    public PrContributionTrendWidgetProvider(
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
        return GitWidgetType.PR_CONTRIBUTION_TREND;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        try {
            return getDataInternal(request);
        } catch (Exception e) {
            log.error("PR Contribution Trend widget failed for analysis {}: {}",
                    request.getAnalysisId(), e.getMessage(), e);
            return ChartWidgetData.builder()
                    .data(List.of())
                    .xField(ChartDataField.DATE.getKey())
                    .yField(ChartDataField.VALUE.getKey())
                    .seriesField(ChartDataField.TYPE.getKey())
                    .meta(Map.of(ChartDataField.VALUE.getKey(), Map.of("alias", ALIAS_IMPACT_SCORE)))
                    .tooltip(Map.of("showMarkers", false))
                    .build();
        }
    }

    private ChartWidgetData getDataInternal(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        // Sort by date for trend
        prs.sort(Comparator.comparing(PullRequest::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())));

        List<Map<String, Object>> data = new ArrayList<>();

        for (PullRequest pr : prs) {
            if (pr.getCreatedAt() == null) {
                continue;
            }

            PrMetricsCalculator.PrWorkTypeMetrics metrics =
                    prMetricsCalculator.calculate(pr, settings);
            WorkTypeBreakdown breakdown = metrics != null ? metrics.workTypeBreakdown() : null;
            if (breakdown == null) {
                continue;
            }
            double score = calculateContributionScore(breakdown, settings);

            if (score > 0) {
                Map<String, Object> point = new HashMap<>();
                point.put(ChartDataField.DATE.getKey(), pr.getCreatedAt().toString());
                point.put(ChartDataField.VALUE.getKey(), score);
                point.put(ChartDataField.TYPE.getKey(), ALIAS_IMPACT_SCORE);
                point.put(ChartDataField.PR_NUMBER.getKey(), pr.getNumber());
                point.put(ChartDataField.TITLE.getKey(), pr.getTitle() != null ? pr.getTitle() : "");

                String authorName = null;
                if (pr.getAuthor() != null) {
                    authorName = pr.getAuthor().name() != null ? pr.getAuthor().name() : pr.getAuthor().email();
                }
                point.put(ChartDataField.AUTHOR.getKey(), authorName);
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
        List<PullRequest> prs = fetchPullRequests(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        return buildPrDetailTable(prs, request, List.of(
                col("number", "#"), col("title", "Title"), col("author", "Author"),
                col("createdAt", "Created"), col("impactScore", "Impact Score"),
                col("state", "State")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            PrMetricsCalculator.PrWorkTypeMetrics metrics = prMetricsCalculator.calculate(pr, settings);
            WorkTypeBreakdown breakdown = metrics != null ? metrics.workTypeBreakdown() : null;
            row.put("impactScore", breakdown != null
                    ? Math.round(calculateContributionScore(breakdown, settings)) : 0);
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.PR_CONTRIBUTION_TREND.getTitle())
                .description(GitWidgetType.PR_CONTRIBUTION_TREND.getDescription())
                .build();
    }
}
