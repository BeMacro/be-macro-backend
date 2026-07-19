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
import com.bemacro.git.domain.valueobject.constants.WorkType;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.common.model.SortDirection;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;
import com.bemacro.git.domain.valueobject.constants.PrColumnKey;

@Slf4j
@Component
public class CommitWorkTypeWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private final CommitMetricsCalculator commitMetricsCalculator;

    public CommitWorkTypeWidgetProvider(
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
        return GitWidgetType.COMMIT_WORK_TYPE_BREAKDOWN;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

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

        int pageNumber = 0;
        int pageSize = 100;
        boolean hasMore = true;

        // Build criteria once
        var criteria = buildCommitCriteria(request);

        // Initial check to see if we need to fallback (no date range results)
        if (request.getDateRange() != null && commitRepository.count(criteria) == 0) {
            log.info("getData: no commits in range, falling back to all commits for analysis {}",
                    request.getAnalysisId());
            criteria = buildCommitCriteriaWithoutDate(request);
        }

        while (hasMore) {
            PortPageable portPageable = PortPageable.of(pageNumber, pageSize, "authorDate", SortDirection.DESC);
            PortPage<Commit> page = commitRepository.find(criteria, portPageable);

            List<Commit> commits = page.getContent();
            if (commits.isEmpty()) {
                break;
            }

            log.debug("Processing batch {} with {} commits for analysis {}", pageNumber, commits.size(),
                    request.getAnalysisId());

            for (Commit commit : commits) {
                GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);

                newWorkLines += metrics.newLines();
                refactorLines += metrics.refactorLines();
                churnLines += metrics.churnLines();
                helpOthersLines += metrics.helpOthersLines();

                // Count commit towards its dominant work type and track ID
                WorkType dominant = metrics.toWorkTypeBreakdown().dominantWorkType();
                commitCounts.merge(dominant, 1, Integer::sum);
                // Only store up to 100 IDs per type to avoid huge JSON response
                if (commitIdsByType.get(dominant).size() < 100) {
                    commitIdsByType.get(dominant).add(commit.getId().value());
                }
            }

            if (page.hasNext()) {
                pageNumber++;
            } else {
                hasMore = false;
            }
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
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        return buildCommitDetailTable(commits, request, List.of(
                CommitColumnKey.SHORT_SHA.toColumnDef(), CommitColumnKey.MESSAGE.toColumnDef(),
                CommitColumnKey.AUTHOR.toColumnDef(),
                CommitColumnKey.DATE.toColumnDef(), PrColumnKey.WORK_TYPE.toColumnDef(),
                CommitColumnKey.ADDITIONS.toColumnDef(), CommitColumnKey.DELETIONS.toColumnDef()), commit -> {
                    Map<String, Object> row = commitToRow(commit);
                    GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
                    row.put("workType", metrics.toWorkTypeBreakdown().dominantWorkType().getLabel());
                    return row;
                });
    }

    private com.bemacro.git.domain.query.CommitFilterCriteria buildCommitCriteria(WidgetRequest request) {
        return com.bemacro.git.domain.query.CommitFilterCriteria.builder()
                .developmentAnalysisId(request.getAnalysisId())
                .authorDateFrom(request.getDateRange() != null && request.getDateRange().getStartDate() != null
                        ? request.getDateRange().getStartDate().atStartOfDay().toInstant(java.time.ZoneOffset.UTC)
                        : null)
                .authorDateTo(request.getDateRange() != null && request.getDateRange().getEndDate() != null
                        ? request.getDateRange().getEndDate().atTime(23, 59, 59).toInstant(java.time.ZoneOffset.UTC)
                        : null)
                .build();
    }

    private com.bemacro.git.domain.query.CommitFilterCriteria buildCommitCriteriaWithoutDate(WidgetRequest request) {
        return com.bemacro.git.domain.query.CommitFilterCriteria.builder()
                .developmentAnalysisId(request.getAnalysisId())
                .build();
    }

}
