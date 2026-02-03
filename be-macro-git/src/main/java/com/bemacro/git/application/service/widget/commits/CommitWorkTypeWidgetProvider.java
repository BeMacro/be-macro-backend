package com.bemacro.git.application.service.widget.commits;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.CommitMetricsCalculator;
import com.bemacro.git.application.service.CommitMetricsCalculator.GitWorkTypeMetrics;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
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
            CommitMetricsCalculator commitMetricsCalculator) {
        super(commitRepository, pullRequestRepository, analysisRepository);
        this.commitMetricsCalculator = commitMetricsCalculator;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.COMMIT_WORK_TYPE_BREAKDOWN;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);

        long newWorkLines = 0;
        long refactorLines = 0;
        long churnLines = 0;
        long helpOthersLines = 0;

        Map<WorkType, Integer> commitCounts = new HashMap<>();
        commitCounts.put(WorkType.NEW_WORK, 0);
        commitCounts.put(WorkType.REFACTOR, 0);
        commitCounts.put(WorkType.CHURN, 0);
        commitCounts.put(WorkType.HELP_OTHERS, 0);

        for (Commit commit : commits) {
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit);

            newWorkLines += metrics.newLines();
            // Refactor = Deleted + Legacy edits
            refactorLines += metrics.linesDeleted() + metrics.legacyLines();
            churnLines += metrics.churnLines();
            helpOthersLines += metrics.helpOthersLines();

            // Count commit towards its dominant work type
            WorkType dominant = metrics.toWorkTypeBreakdown().dominantWorkType();
            commitCounts.merge(dominant, 1, Integer::sum);
        }

        List<Map<String, Object>> data = new ArrayList<>();
        addWorkTypeData(data, WorkType.NEW_WORK, newWorkLines, commitCounts.get(WorkType.NEW_WORK));
        addWorkTypeData(data, WorkType.REFACTOR, refactorLines, commitCounts.get(WorkType.REFACTOR));
        addWorkTypeData(data, WorkType.CHURN, churnLines, commitCounts.get(WorkType.CHURN));
        addWorkTypeData(data, WorkType.HELP_OTHERS, helpOthersLines, commitCounts.get(WorkType.HELP_OTHERS));

        return ChartWidgetData.builder()
                .data(data)
                .angleField(ChartDataField.VALUE.getKey())
                .colorField(ChartDataField.TYPE.getKey())
                .build();
    }

    private void addWorkTypeData(List<Map<String, Object>> data, WorkType type, long value, int count) {
        if (value > 0 || count > 0) {
            Map<String, Object> point = new HashMap<>();
            point.put(ChartDataField.TYPE.getKey(), type.getLabel());
            point.put(ChartDataField.VALUE.getKey(), value);
            point.put(ChartDataField.COUNT.getKey(), count);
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
