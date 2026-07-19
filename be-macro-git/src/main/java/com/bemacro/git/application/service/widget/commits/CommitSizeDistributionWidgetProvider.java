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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class CommitSizeDistributionWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private static final String BUCKET_XS = "XS";
    private static final String BUCKET_S = "S";
    private static final String BUCKET_M = "M";
    private static final String BUCKET_L = "L";
    private static final String BUCKET_XL = "XL";

    private static final int MAX_COMMIT_IDS_PER_BUCKET = 100;

    private final CommitMetricsCalculator commitMetricsCalculator;

    public CommitSizeDistributionWidgetProvider(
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
        return GitWidgetType.COMMIT_SIZE_DISTRIBUTION;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        Map<String, Integer> bucketCounts = initBucketMap();
        Map<String, List<String>> bucketCommitIds = new LinkedHashMap<>();
        for (String bucket : bucketCounts.keySet()) {
            bucketCommitIds.put(bucket, new ArrayList<>());
        }

        for (Commit commit : commits) {
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
            int totalLines = metrics.linesAdded() + metrics.linesDeleted();
            String bucket = classifySize(totalLines);

            bucketCounts.merge(bucket, 1, Integer::sum);
            if (bucketCommitIds.get(bucket).size() < MAX_COMMIT_IDS_PER_BUCKET) {
                bucketCommitIds.get(bucket).add(commit.getId().value());
            }
        }

        List<Map<String, Object>> data = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : bucketCounts.entrySet()) {
            if (entry.getValue() > 0) {
                Map<String, Object> point = new HashMap<>();
                point.put(ChartDataField.TYPE.getKey(), entry.getKey());
                point.put(ChartDataField.VALUE.getKey(), entry.getValue());
                point.put("commitIds", bucketCommitIds.get(entry.getKey()));
                data.add(point);
            }
        }

        return ChartWidgetData.builder()
                .data(data)
                .angleField(ChartDataField.VALUE.getKey())
                .colorField(ChartDataField.TYPE.getKey())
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
                CommitColumnKey.ADDITIONS.toColumnDef(),
                CommitColumnKey.DELETIONS.toColumnDef(),
                TableWidgetData.ColumnDef.builder()
                        .key("sizeCategory").dataIndex("sizeCategory").title("Size").sorter(true).build()
        ), commit -> {
            Map<String, Object> row = commitToRow(commit);
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
            int totalLines = metrics.linesAdded() + metrics.linesDeleted();
            row.put("sizeCategory", classifySize(totalLines));
            return row;
        });
    }

    private static String classifySize(int totalLines) {
        if (totalLines < 10) return BUCKET_XS;
        if (totalLines < 50) return BUCKET_S;
        if (totalLines < 200) return BUCKET_M;
        if (totalLines < 500) return BUCKET_L;
        return BUCKET_XL;
    }

    private static Map<String, Integer> initBucketMap() {
        Map<String, Integer> buckets = new LinkedHashMap<>();
        buckets.put(BUCKET_XS, 0);
        buckets.put(BUCKET_S, 0);
        buckets.put(BUCKET_M, 0);
        buckets.put(BUCKET_L, 0);
        buckets.put(BUCKET_XL, 0);
        return buckets;
    }
}
