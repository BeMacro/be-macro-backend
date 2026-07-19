package com.bemacro.git.application.service.widget.prs;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.constants.ChartDataField;
import com.bemacro.git.domain.valueobject.constants.PrColumnKey;
import com.bemacro.git.domain.valueobject.constants.PullRequestState;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.domain.WidgetType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Provider for Open PR Aging widget.
 * Buckets currently open PRs by age to visualize stale PR distribution.
 */
@Slf4j
@Component
public class OpenPrAgingWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private static final String BUCKET_LESS_THAN_1_DAY = "<1 day";
    private static final String BUCKET_1_TO_3_DAYS = "1-3 days";
    private static final String BUCKET_3_TO_7_DAYS = "3-7 days";
    private static final String BUCKET_7_PLUS_DAYS = "7+ days";

    private static final List<String> BUCKET_ORDER = List.of(
            BUCKET_LESS_THAN_1_DAY, BUCKET_1_TO_3_DAYS, BUCKET_3_TO_7_DAYS, BUCKET_7_PLUS_DAYS);

    public OpenPrAgingWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.OPEN_PR_AGING;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        return executeSafely(request, () -> {
            List<PullRequest> allPrs = fetchPullRequests(request);
            Instant now = Instant.now();

            List<PullRequest> openPrs = allPrs.stream()
                    .filter(pr -> pr.getState() == PullRequestState.OPEN)
                    .toList();

            Map<String, Integer> bucketCounts = new LinkedHashMap<>();
            for (String bucket : BUCKET_ORDER) {
                bucketCounts.put(bucket, 0);
            }

            for (PullRequest pr : openPrs) {
                if (pr.getCreatedAt() == null) {
                    continue;
                }
                long ageDays = Duration.between(pr.getCreatedAt(), now).toDays();
                String bucket = classifyAgeBucket(ageDays);
                bucketCounts.merge(bucket, 1, Integer::sum);
            }

            List<Map<String, Object>> data = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : bucketCounts.entrySet()) {
                Map<String, Object> point = new HashMap<>();
                point.put(ChartDataField.TYPE.getKey(), entry.getKey());
                point.put(ChartDataField.VALUE.getKey(), entry.getValue());
                data.add(point);
            }

            return ChartWidgetData.builder()
                    .data(data)
                    .angleField(ChartDataField.VALUE.getKey())
                    .colorField(ChartDataField.TYPE.getKey())
                    .build();
        }, () -> ChartWidgetData.builder()
                .data(List.of())
                .angleField(ChartDataField.VALUE.getKey())
                .colorField(ChartDataField.TYPE.getKey())
                .build());
    }

    private String classifyAgeBucket(long ageDays) {
        if (ageDays < 1) {
            return BUCKET_LESS_THAN_1_DAY;
        } else if (ageDays < 3) {
            return BUCKET_1_TO_3_DAYS;
        } else if (ageDays < 7) {
            return BUCKET_3_TO_7_DAYS;
        } else {
            return BUCKET_7_PLUS_DAYS;
        }
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        Instant now = Instant.now();
        List<PullRequest> openPrs = fetchPullRequests(request).stream()
                .filter(pr -> pr.getState() == PullRequestState.OPEN)
                .toList();

        return buildPrDetailTable(openPrs, request, List.of(
                PrColumnKey.NUMBER.toColumnDef(), PrColumnKey.TITLE.toColumnDef(),
                PrColumnKey.AUTHOR.toColumnDef(), PrColumnKey.CREATED_AT.toColumnDef(),
                PrColumnKey.AGE_DAYS.toColumnDef()
        ), pr -> {
            Map<String, Object> row = prToRow(pr);
            row.put(PrColumnKey.AGE_DAYS.getKey(), pr.getCreatedAt() != null
                    ? Duration.between(pr.getCreatedAt(), now).toDays() : null);
            return row;
        });
    }
}
