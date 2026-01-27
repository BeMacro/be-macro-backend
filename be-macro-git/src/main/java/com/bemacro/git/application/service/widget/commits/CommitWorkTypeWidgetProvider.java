package com.bemacro.git.application.service.widget.commits;

import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.EffectiveSettingsService;
import com.bemacro.git.application.service.ConfigHashService;
import com.bemacro.git.application.service.WorkTypeCalculator;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.metrics.ComputedCommitMetrics;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.git.application.service.widget.constants.ChartDataField;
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

    private final WorkTypeCalculator workTypeCalculator;
    private final EffectiveSettingsService effectiveSettingsService;
    private final ConfigHashService configHashService;

    public CommitWorkTypeWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            WorkTypeCalculator workTypeCalculator,
            EffectiveSettingsService effectiveSettingsService,
            ConfigHashService configHashService) {
        super(commitRepository, pullRequestRepository, analysisRepository);
        this.workTypeCalculator = workTypeCalculator;
        this.effectiveSettingsService = effectiveSettingsService;
        this.configHashService = configHashService;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.COMMIT_WORK_TYPE_BREAKDOWN;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(request.getAnalysisId());
        String configHash = configHashService.calculateHash(settings);

        WorkTypeBreakdown totalBreakdown = WorkTypeBreakdown.empty();

        for (Commit commit : commits) {
            ComputedCommitMetrics metrics;
            if (commit.needsMetricRecalculation(configHash)) {
                metrics = workTypeCalculator.calculateForCommit(commit, settings, configHash);
            } else {
                metrics = commit.getComputedMetrics();
            }

            if (metrics != null) {
                totalBreakdown = totalBreakdown.add(metrics.workTypeBreakdown());
            }
        }

        List<Map<String, Object>> data = new ArrayList<>();
        addWorkTypeData(data, WorkType.NEW_WORK, totalBreakdown.newWorkPercentage());
        addWorkTypeData(data, WorkType.REFACTOR, totalBreakdown.refactorPercentage());
        addWorkTypeData(data, WorkType.CHURN, totalBreakdown.churnPercentage());
        addWorkTypeData(data, WorkType.HELP_OTHERS, totalBreakdown.helpOthersPercentage());

        return ChartWidgetData.builder()
                .data(data)
                .angleField(ChartDataField.VALUE.getKey())
                .colorField(ChartDataField.TYPE.getKey())
                .build();
    }

    private void addWorkTypeData(List<Map<String, Object>> data, WorkType type, double value) {
        if (value > 0) {
            Map<String, Object> point = new HashMap<>();
            point.put(ChartDataField.TYPE.getKey(), type.getLabel());
            point.put(ChartDataField.VALUE.getKey(), value);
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
