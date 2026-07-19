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
import com.bemacro.git.domain.valueobject.constants.ChartDataField;
import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;
import com.bemacro.git.domain.valueobject.constants.WorkType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.domain.WidgetType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Slf4j
@Component
public class WorkTypeInvestmentTrendWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private final CommitMetricsCalculator commitMetricsCalculator;

    public WorkTypeInvestmentTrendWidgetProvider(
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
        return GitWidgetType.WORK_TYPE_INVESTMENT_TREND;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        // Accumulate lines per work type per week
        Map<LocalDate, WeeklyWorkTypeAccumulator> weeklyData = new TreeMap<>();

        for (Commit commit : commits) {
            LocalDate weekStart = toWeekStart(commit.getAuthorDate());
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);

            weeklyData.computeIfAbsent(weekStart, k -> new WeeklyWorkTypeAccumulator())
                    .add(metrics.newLines(), metrics.refactorLines(),
                            metrics.churnLines(), metrics.helpOthersLines());
        }

        List<Map<String, Object>> data = new ArrayList<>();
        for (Map.Entry<LocalDate, WeeklyWorkTypeAccumulator> entry : weeklyData.entrySet()) {
            String weekDate = entry.getKey().toString();
            WeeklyWorkTypeAccumulator accumulator = entry.getValue();
            long totalLines = accumulator.totalLines();

            if (totalLines == 0) {
                continue;
            }

            for (WorkType workType : WorkType.values()) {
                long lines = accumulator.getLinesForType(workType);
                double percentage = Math.round((double) lines / totalLines * 10000.0) / 100.0;

                Map<String, Object> point = new HashMap<>();
                point.put(ChartDataField.DATE.getKey(), weekDate);
                point.put(ChartDataField.VALUE.getKey(), percentage);
                point.put(ChartDataField.TYPE.getKey(), workType.getLabel());
                data.add(point);
            }
        }

        return ChartWidgetData.builder()
                .data(data)
                .xField(ChartDataField.DATE.getKey())
                .yField(ChartDataField.VALUE.getKey())
                .seriesField(ChartDataField.TYPE.getKey())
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
                CommitColumnKey.SHORT_SHA.toColumnDef(),
                CommitColumnKey.MESSAGE.toColumnDef(),
                CommitColumnKey.AUTHOR.toColumnDef(),
                CommitColumnKey.DATE.toColumnDef(),
                CommitColumnKey.WORK_TYPE.toColumnDef(),
                CommitColumnKey.ADDITIONS.toColumnDef(),
                CommitColumnKey.DELETIONS.toColumnDef()
        ), commit -> {
            Map<String, Object> row = commitToRow(commit);
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
            row.put(CommitColumnKey.WORK_TYPE.getKey(),
                    metrics.toWorkTypeBreakdown().dominantWorkType().getLabel());
            return row;
        });
    }

    private static class WeeklyWorkTypeAccumulator {
        long newWorkLines;
        long refactorLines;
        long churnLines;
        long helpOthersLines;

        void add(int newWork, int refactor, int churn, int helpOthers) {
            newWorkLines += newWork;
            refactorLines += refactor;
            churnLines += churn;
            helpOthersLines += helpOthers;
        }

        long totalLines() {
            return newWorkLines + refactorLines + churnLines + helpOthersLines;
        }

        long getLinesForType(WorkType type) {
            return switch (type) {
                case NEW_WORK -> newWorkLines;
                case REFACTOR -> refactorLines;
                case CHURN -> churnLines;
                case HELP_OTHERS -> helpOthersLines;
            };
        }
    }
}
