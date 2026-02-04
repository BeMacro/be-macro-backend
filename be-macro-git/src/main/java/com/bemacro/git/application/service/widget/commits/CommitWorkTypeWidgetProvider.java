package com.bemacro.git.application.service.widget.commits;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.CommitMetricsCalculator;
import com.bemacro.git.application.service.CommitMetricsCalculator.GitWorkTypeMetrics;
import com.bemacro.git.application.service.EffectiveSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.constants.ChartDataField;
import com.bemacro.git.domain.valueobject.constants.WorkType;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.ChartWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class CommitWorkTypeWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private final CommitMetricsCalculator commitMetricsCalculator;

    public CommitWorkTypeWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            EffectiveSettingsService effectiveSettingsService,
            CommitMetricsCalculator commitMetricsCalculator) {
        super(commitRepository, pullRequestRepository, analysisRepository, effectiveSettingsService);
        this.commitMetricsCalculator = commitMetricsCalculator;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.COMMIT_WORK_TYPE_BREAKDOWN;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        EffectiveAnalysisSettings settings = getEffectiveSettings(request);

        long newWorkLines = 0;
        long refactorLines = 0;
        long churnLines = 0;
        long helpOthersLines = 0;

        Map<WorkType, Integer> commitCounts = new HashMap<>();
        Map<WorkType, List<String>> commitIdsByType = new HashMap<>();

        for (WorkType type : WorkType.values()) {
            commitCounts.put(type, 0);
            commitIdsByType.put(type, new ArrayList<>());
        }

        for (Commit commit : commits) {
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);

            newWorkLines += metrics.newLines();
            refactorLines += metrics.refactorLines();
            churnLines += metrics.churnLines();
            helpOthersLines += metrics.helpOthersLines();

            // Count commit towards its dominant work type and track ID
            WorkType dominant = metrics.toWorkTypeBreakdown().dominantWorkType();
            commitCounts.merge(dominant, 1, Integer::sum);
            commitIdsByType.get(dominant).add(commit.getId().value());
        }

        List<Map<String, Object>> data = new ArrayList<>();
        addWorkTypeData(data, WorkType.NEW_WORK, newWorkLines, commitCounts.get(WorkType.NEW_WORK),
                commitIdsByType.get(WorkType.NEW_WORK));
        addWorkTypeData(data, WorkType.REFACTOR, refactorLines, commitCounts.get(WorkType.REFACTOR),
                commitIdsByType.get(WorkType.REFACTOR));
        addWorkTypeData(data, WorkType.CHURN, churnLines, commitCounts.get(WorkType.CHURN),
                commitIdsByType.get(WorkType.CHURN));
        addWorkTypeData(data, WorkType.HELP_OTHERS, helpOthersLines, commitCounts.get(WorkType.HELP_OTHERS),
                commitIdsByType.get(WorkType.HELP_OTHERS));

        return ChartWidgetData.builder()
                .data(data)
                .angleField(ChartDataField.VALUE.getKey())
                .colorField(ChartDataField.TYPE.getKey())
                .build();
    }

    private void addWorkTypeData(List<Map<String, Object>> data, WorkType type, long value, int count,
            List<String> commitIds) {
        if (value > 0 || count > 0) {
            Map<String, Object> point = new HashMap<>();
            point.put(ChartDataField.TYPE.getKey(), type.getLabel());
            point.put(ChartDataField.VALUE.getKey(), value);
            point.put(ChartDataField.COUNT.getKey(), count);
            point.put("commitIds", commitIds);
            data.add(point);
        }
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .title(GitWidgetType.COMMIT_WORK_TYPE_BREAKDOWN.getTitle())
                .description(GitWidgetType.COMMIT_WORK_TYPE_BREAKDOWN.getDescription())
                .build();
    }
}
