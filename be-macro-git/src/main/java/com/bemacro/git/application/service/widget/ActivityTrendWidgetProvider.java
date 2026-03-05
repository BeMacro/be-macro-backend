package com.bemacro.git.application.service.widget;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.domain.valueobject.constants.ChartDataField;
import com.bemacro.git.domain.valueobject.constants.TableColumnKey;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ActivityTrendWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    public ActivityTrendWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_ACTIVITY_TREND;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        List<PullRequest> prs = fetchPullRequests(request);

        LocalDate start = request.getDateRange().getStartDate();
        LocalDate end = request.getDateRange().getEndDate();

        // Group by Date
        Map<LocalDate, Long> commitsByDate = commits.stream()
                .filter(c -> c.getAuthorDate() != null)
                .collect(Collectors.groupingBy(
                        c -> c.getAuthorDate().atZone(ZoneOffset.UTC).toLocalDate(),
                        Collectors.counting()));

        Map<LocalDate, Long> prsMergedByDate = prs.stream()
                .filter(pr -> pr.getMergedAt() != null)
                .collect(Collectors.groupingBy(
                        pr -> pr.getMergedAt().atZone(ZoneOffset.UTC).toLocalDate(),
                        Collectors.counting()));

        Map<LocalDate, Long> prsOpenedByDate = prs.stream()
                .filter(pr -> pr.getCreatedAt() != null)
                .collect(Collectors.groupingBy(
                        pr -> pr.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate(),
                        Collectors.counting()));

        List<Map<String, Object>> data = new ArrayList<>();

        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            String dateStr = date.toString();

            // Commits
            Map<String, Object> commitPoint = new HashMap<>();
            commitPoint.put(ChartDataField.DATE.getKey(), dateStr);
            commitPoint.put(ChartDataField.TYPE.getKey(), TableColumnKey.COMMITS.getLabel());
            commitPoint.put(ChartDataField.VALUE.getKey(), commitsByDate.getOrDefault(date, 0L));
            data.add(commitPoint);

            // PRs Merged
            Map<String, Object> mergedPoint = new HashMap<>();
            mergedPoint.put(ChartDataField.DATE.getKey(), dateStr);
            mergedPoint.put(ChartDataField.TYPE.getKey(), TableColumnKey.PRS_MERGED.getLabel());
            mergedPoint.put(ChartDataField.VALUE.getKey(), prsMergedByDate.getOrDefault(date, 0L));
            data.add(mergedPoint);

            // PRs Opened
            Map<String, Object> openedPoint = new HashMap<>();
            openedPoint.put(ChartDataField.DATE.getKey(), dateStr);
            openedPoint.put(ChartDataField.TYPE.getKey(), TableColumnKey.PRS_OPENED.getLabel());
            mergedPoint.put(ChartDataField.VALUE.getKey(), prsOpenedByDate.getOrDefault(date, 0L));
            data.add(openedPoint);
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

        return buildCommitDetailTable(commits, request, List.of(
                col("shortSha", "SHA"), col("message", "Message"), col("author", "Author"),
                col("authorDate", "Date"), col("additions", "Additions"),
                col("deletions", "Deletions"), col("filesChanged", "Files")
        ), this::commitToRow);
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.GIT_ACTIVITY_TREND.getTitle())
                .description(GitWidgetType.GIT_ACTIVITY_TREND.getDescription())
                .build();
    }
}
