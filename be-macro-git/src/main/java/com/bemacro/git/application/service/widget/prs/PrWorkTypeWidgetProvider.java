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
import com.bemacro.git.domain.valueobject.constants.WorkType;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * Widget provider for Pull Request Work Type Breakdown.
 * Shows the distribution of work types (New Work, Refactor, Churn, Help Others)
 * across all commits in Pull Requests within the selected period.
 *
 * Similar to CommitWorkTypeWidgetProvider but aggregates at PR level.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class PrWorkTypeWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private final PrMetricsCalculator prMetricsCalculator;

    public PrWorkTypeWidgetProvider(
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
        return GitWidgetType.PR_WORK_TYPE_BREAKDOWN;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        long newWorkLines = 0;
        long refactorLines = 0;
        long churnLines = 0;
        long helpOthersLines = 0;

        Map<WorkType, Integer> prCounts = new HashMap<>();
        Map<WorkType, List<String>> prIdsByType = new HashMap<>();

        for (WorkType type : WorkType.values()) {
            prCounts.put(type, 0);
            prIdsByType.put(type, new ArrayList<>());
        }

        // Fetch PRs for the analysis
        List<PullRequest> prs = fetchPullRequests(request);

        log.debug("Processing {} PRs for work type breakdown for analysis {}",
                prs.size(), request.getAnalysisId());

        for (PullRequest pr : prs) {
            PrMetricsCalculator.PrWorkTypeMetrics metrics =
                    prMetricsCalculator.calculate(pr, settings);

            newWorkLines += metrics.newLines();
            refactorLines += metrics.refactorLines();
            churnLines += metrics.churnLines();
            helpOthersLines += metrics.helpOthersLines();

            // Count PR towards its dominant work type and track ID
            WorkType dominant = workTypeFromString(metrics.dominantWorkType());
            prCounts.merge(dominant, 1, Integer::sum);
            // Only store up to 100 IDs per type to avoid huge JSON response
            if (prIdsByType.get(dominant).size() < 100) {
                prIdsByType.get(dominant).add(pr.getId().toString());
            }
        }

        List<Map<String, Object>> data = new ArrayList<>();
        addWorkTypeData(data, WorkType.NEW_WORK, newWorkLines, prCounts.get(WorkType.NEW_WORK),
                prIdsByType.get(WorkType.NEW_WORK));
        addWorkTypeData(data, WorkType.REFACTOR, refactorLines, prCounts.get(WorkType.REFACTOR),
                prIdsByType.get(WorkType.REFACTOR));
        addWorkTypeData(data, WorkType.CHURN, churnLines, prCounts.get(WorkType.CHURN),
                prIdsByType.get(WorkType.CHURN));
        addWorkTypeData(data, WorkType.HELP_OTHERS, helpOthersLines, prCounts.get(WorkType.HELP_OTHERS),
                prIdsByType.get(WorkType.HELP_OTHERS));

        return ChartWidgetData.builder()
                .data(data)
                .angleField(ChartDataField.VALUE.getKey())
                .colorField(ChartDataField.TYPE.getKey())
                .build();
    }

    private void addWorkTypeData(List<Map<String, Object>> data, WorkType type, long value, int count,
            List<String> prIds) {
        if (value > 0 || count > 0) {
            Map<String, Object> point = new HashMap<>();
            point.put(ChartDataField.TYPE.getKey(), type.getLabel());
            point.put(ChartDataField.VALUE.getKey(), value);
            point.put(ChartDataField.COUNT.getKey(), count);
            point.put("prIds", prIds);
            data.add(point);
        }
    }

    private WorkType workTypeFromString(String type) {
        if (type == null) return WorkType.NEW_WORK;
        try {
            return WorkType.valueOf(type);
        } catch (IllegalArgumentException e) {
            return WorkType.NEW_WORK;
        }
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
                col("state", "State"), col("workType", "Work Type"),
                col("additions", "Additions"), col("deletions", "Deletions")
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            PrMetricsCalculator.PrWorkTypeMetrics metrics = prMetricsCalculator.calculate(pr, settings);
            row.put("workType", metrics.dominantWorkType());
            row.put("additions", pr.hasComputedMetrics() ? pr.getComputedMetrics().totalAdditions() : 0);
            row.put("deletions", pr.hasComputedMetrics() ? pr.getComputedMetrics().totalDeletions() : 0);
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.PR_WORK_TYPE_BREAKDOWN.getTitle())
                .description(GitWidgetType.PR_WORK_TYPE_BREAKDOWN.getDescription())
                .build();
    }
}
