package com.bemacro.git.application.service.widget;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.CommitMetricsCalculator;
import com.bemacro.git.application.service.CommitMetricsCalculator.GitWorkTypeMetrics;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.domain.valueobject.constants.TableColumnKey;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.PageCriteria;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
public class TopContributorsWidgetProvider extends AbstractGitWidgetProvider<TableWidgetData> {

    private static final String KEY_EMAIL = "email";

    private final CommitMetricsCalculator commitMetricsCalculator;

    public TopContributorsWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            CommitMetricsCalculator commitMetricsCalculator) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
        this.commitMetricsCalculator = commitMetricsCalculator;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_TOP_CONTRIBUTORS;
    }

    @Override
    public TableWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        List<PullRequest> prs = fetchPullRequests(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        // Group commits by author email
        Map<String, List<Commit>> commitsByAuthor = commits.stream()
                .collect(Collectors.groupingBy(c -> c.getAuthor().email().toLowerCase()));

        // Group PRs by author email
        Map<String, Long> prsByAuthor = prs.stream()
                .collect(Collectors.groupingBy(
                        pr -> pr.getAuthor().email().toLowerCase(),
                        Collectors.counting()));

        List<Map<String, Object>> rows = commitsByAuthor.entrySet().stream()
                .map(entry -> {
                    String email = entry.getKey();
                    List<Commit> authorCommits = entry.getValue();
                    String name = authorCommits.get(0).getAuthor().name(); // Use name from first commit

                    int commitCount = authorCommits.size();
                    int prCount = prsByAuthor.getOrDefault(email, 0L).intValue();

                    double totalScore = 0;
                    WorkTypeBreakdown totalBreakdown = WorkTypeBreakdown.empty();

                    for (Commit commit : authorCommits) {
                        GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
                        WorkTypeBreakdown breakdown = metrics.toWorkTypeBreakdown();

                        totalBreakdown = totalBreakdown.add(breakdown);
                        totalScore += calculateContributionScore(breakdown, settings);
                    }

                    Map<String, Object> row = new HashMap<>();
                    row.put(TableColumnKey.AUTHOR.getKey(), name != null ? name : email);
                    row.put(KEY_EMAIL, email);
                    row.put(TableColumnKey.COMMITS.getKey(), commitCount);
                    row.put(TableColumnKey.PRS.getKey(), prCount);
                    row.put(TableColumnKey.IMPACT.getKey(), totalScore);
                    row.put(TableColumnKey.WORK_TYPE.getKey(), totalBreakdown.dominantWorkType().getLabel());

                    return row;
                })
                .sorted(Comparator
                        .comparingDouble((Map<String, Object> r) -> (Double) r.get(TableColumnKey.IMPACT.getKey()))
                        .reversed())
                .collect(Collectors.toList());

        // Pagination
        PageCriteria pageCriteria = request.getPage();
        int page = pageCriteria.getPage();
        int size = pageCriteria.getSize();

        int from = page * size;
        int to = Math.min(from + size, rows.size());

        List<Map<String, Object>> pagedRows;
        if (from >= rows.size()) {
            pagedRows = List.of();
        } else {
            pagedRows = rows.subList(from, to);
        }

        return TableWidgetData.builder()
                .rows(pagedRows)
                .total(rows.size())
                .columns(getColumns())
                .build();
    }

    // Logic from WorkTypeCalculator.calculateContributionScore
    private double calculateContributionScore(WorkTypeBreakdown breakdown, DevelopmentAnalysisSettingsSnapshot settings) {
        return (breakdown.newWorkLines() * settings.newWorkMultiplier())
                + (breakdown.refactorLines() * settings.refactorMultiplier())
                + (breakdown.churnLines() * settings.churnMultiplier())
                + (breakdown.helpOthersLines() * settings.helpOthersMultiplier());
    }

    private List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                column(TableColumnKey.AUTHOR.getLabel(), TableColumnKey.AUTHOR.getKey(), true),
                column(TableColumnKey.IMPACT.getLabel(), TableColumnKey.IMPACT.getKey(), true),
                column(TableColumnKey.COMMITS.getLabel(), TableColumnKey.COMMITS.getKey(), true),
                column(TableColumnKey.PRS.getLabel(), TableColumnKey.PRS.getKey(), true),
                column(TableColumnKey.WORK_TYPE.getLabel(), TableColumnKey.WORK_TYPE.getKey(), false));
    }

    private TableWidgetData.ColumnDef column(String title, String key, boolean sortable) {
        return TableWidgetData.ColumnDef.builder()
                .title(title)
                .dataIndex(key)
                .key(key)
                .sorter(sortable)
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
                col("deletions", "Deletions"), col("filesChanged", "Files Changed")
        ), this::commitToRow);
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.GIT_TOP_CONTRIBUTORS.getTitle())
                .description(GitWidgetType.GIT_TOP_CONTRIBUTORS.getDescription())
                .build();
    }
}
