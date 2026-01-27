package com.bemacro.git.application.service.widget;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.EffectiveSettingsService;
import com.bemacro.git.application.service.ConfigHashService;
import com.bemacro.git.application.service.WorkTypeCalculator;
import com.bemacro.git.application.service.widget.constants.TableColumnKey;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.metrics.ComputedCommitMetrics;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.PageCriteria;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.TableWidgetData;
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

    private final WorkTypeCalculator workTypeCalculator;
    private final EffectiveSettingsService effectiveSettingsService;
    private final ConfigHashService configHashService;

    public TopContributorsWidgetProvider(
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
        return GitWidgetType.GIT_TOP_CONTRIBUTORS;
    }

    @Override
    public TableWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        List<PullRequest> prs = fetchPullRequests(request);
        EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(request.getAnalysisId());
        String configHash = configHashService.calculateHash(settings);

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
                        ComputedCommitMetrics metrics;
                        if (commit.needsMetricRecalculation(configHash)) {
                            metrics = workTypeCalculator.calculateForCommit(commit, settings, configHash);
                        } else {
                            metrics = commit.getComputedMetrics();
                        }

                        if (metrics != null) {
                            totalScore += metrics.contributionScore();
                            totalBreakdown = totalBreakdown.add(metrics.workTypeBreakdown());
                        }
                    }

                    Map<String, Object> row = new HashMap<>();
                    row.put(TableColumnKey.AUTHOR.getKey(), name != null ? name : email);
                    row.put(KEY_EMAIL, email);
                    row.put(TableColumnKey.COMMITS.getKey(), commitCount);
                    row.put(TableColumnKey.PRS.getKey(), prCount);
                    row.put(TableColumnKey.IMPACT.getKey(), totalScore);
                    row.put(TableColumnKey.WORK_TYPE.getKey(), totalBreakdown.dominantWorkType().name());

                    return row;
                })
                .sorted(Comparator
                        .comparingDouble((Map<String, Object> r) -> (Double) r.get(TableColumnKey.IMPACT.getKey()))
                        .reversed())
                .collect(Collectors.toList());

        // Pagination
        PageCriteria pageCriteria = request.getPage();
        int page = pageCriteria != null ? pageCriteria.getPage() : 0;
        int size = pageCriteria != null ? pageCriteria.getSize() : 10;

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
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .title(GitWidgetType.GIT_TOP_CONTRIBUTORS.getTitle())
                .description(GitWidgetType.GIT_TOP_CONTRIBUTORS.getDescription())
                .build();
    }
}
