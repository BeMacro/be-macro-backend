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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Slf4j
@Component
public class ChurnRateTrendWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private final CommitMetricsCalculator commitMetricsCalculator;

    public ChurnRateTrendWidgetProvider(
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
        return GitWidgetType.CHURN_RATE_TREND;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        // Group metrics by week start date
        Map<LocalDate, WeeklyChurnAccumulator> weeklyData = new TreeMap<>();

        for (Commit commit : commits) {
            LocalDate weekStart = toWeekStart(commit.getAuthorDate());
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);

            weeklyData.computeIfAbsent(weekStart, k -> new WeeklyChurnAccumulator())
                    .add(metrics.churnLines(), metrics.totalChanges());
        }

        List<Map<String, Object>> data = new ArrayList<>();
        for (Map.Entry<LocalDate, WeeklyChurnAccumulator> entry : weeklyData.entrySet()) {
            WeeklyChurnAccumulator accumulator = entry.getValue();
            double churnPercentage = accumulator.totalChangedLines > 0
                    ? (double) accumulator.churnLines / accumulator.totalChangedLines * 100.0
                    : 0.0;

            Map<String, Object> point = new HashMap<>();
            point.put(ChartDataField.DATE.getKey(), entry.getKey().toString());
            point.put(ChartDataField.VALUE.getKey(), Math.round(churnPercentage * 100.0) / 100.0);
            point.put(ChartDataField.COUNT.getKey(), accumulator.commitCount);
            data.add(point);
        }

        return ChartWidgetData.builder()
                .data(data)
                .xField(ChartDataField.DATE.getKey())
                .yField(ChartDataField.VALUE.getKey())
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
                CommitColumnKey.CHURN.toColumnDef(),
                CommitColumnKey.ADDITIONS.toColumnDef(),
                CommitColumnKey.DELETIONS.toColumnDef()
        ), commit -> {
            Map<String, Object> row = commitToRow(commit);
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
            row.put(CommitColumnKey.CHURN.getKey(), metrics.churnLines());
            return row;
        });
    }

    private static class WeeklyChurnAccumulator {
        long churnLines;
        long totalChangedLines;
        int commitCount;

        void add(int churn, int totalChanges) {
            churnLines += churn;
            totalChangedLines += totalChanges;
            commitCount++;
        }
    }
}
