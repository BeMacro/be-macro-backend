package com.bemacro.git.application.service.widget.commits;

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
import com.bemacro.git.domain.valueobject.constants.TableColumnKey;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.widget.domain.valueobject.SortDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.PageCriteria;
import com.bemacro.widget.application.dto.request.SortCriteria;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
public class CommitListWidgetProvider extends AbstractGitWidgetProvider<TableWidgetData> {

    private static final String SORT_FIELD_CONTRIBUTION_SCORE = "contributionScore";

    private final CommitMetricsCalculator commitMetricsCalculator;

    public CommitListWidgetProvider(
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
        return GitWidgetType.GIT_COMMIT_LIST;
    }

    @Override
    public TableWidgetData getData(WidgetRequest request) {
        try {
            return getDataInternal(request);
        } catch (Exception e) {
            log.error("Error building commit list widget for analysis {}", request.getAnalysisId(), e);
            return TableWidgetData.builder()
                    .rows(List.of())
                    .total(0)
                    .columns(getColumns())
                    .build();
        }
    }

    private TableWidgetData getDataInternal(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        if (request.getFilters() != null) {
            Object idsFilter = request.getFilters().get("ids");
            Set<String> idSet;
            if (idsFilter instanceof List<?> idList) {
                idSet = idList.stream().map(Object::toString).collect(Collectors.toSet());
            } else if (idsFilter != null && StringUtils.isNotBlank(idsFilter.toString())) {
                idSet = java.util.Arrays.stream(idsFilter.toString().split(","))
                        .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
            } else {
                idSet = null;
            }
            if (CollectionUtils.isNotEmpty(idSet)) {
                commits = commits.stream()
                        .filter(c -> c.getId() != null && idSet.contains(c.getId().value()))
                        .toList();
            }

            Object filterVal = request.getFilters().get("workType");
            if (filterVal == null)
                filterVal = request.getFilters().get("work_type");

            if (filterVal != null) {
                String filter = filterVal.toString().trim();
                commits = commits.stream()
                        .filter(c -> {
                            GitWorkTypeMetrics m = commitMetricsCalculator.calculate(c, settings);
                            WorkTypeBreakdown b = m.toWorkTypeBreakdown();
                            return b.dominantWorkType().name().equalsIgnoreCase(filter)
                                    || b.dominantWorkType().getLabel().equalsIgnoreCase(filter);
                        })
                        .toList();
            }
        }

        Comparator<Commit> comparator;
        SortCriteria sort = request.getSort();

        if (sort != null && sort.getField() != null) {
            String field = sort.getField();
            if (SORT_FIELD_CONTRIBUTION_SCORE.equals(field) || "impact".equals(field)) {
                comparator = Comparator.comparingDouble(c -> {
                    GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(c, settings);
                    return calculateContributionScore(metrics.toWorkTypeBreakdown(), settings);
                });
            } else if ("additions".equals(field)) {
                comparator = Comparator.comparingInt(c -> commitMetricsCalculator.calculate(c, settings).linesAdded());
            } else if ("deletions".equals(field)) {
                comparator = Comparator
                        .comparingInt(c -> commitMetricsCalculator.calculate(c, settings).linesDeleted());
            } else if ("workType".equals(field)) {
                comparator = Comparator.comparing(
                        (Commit c) -> commitMetricsCalculator.calculate(c, settings).toWorkTypeBreakdown()
                                .dominantWorkType().getLabel());
            } else if ("files".equals(field)) {
                comparator = Comparator.comparingInt(Commit::fileCount);
            } else if ("date".equals(field) || "authorDate".equals(field)) {
                comparator = Comparator.comparing(Commit::getAuthorDate,
                        Comparator.nullsLast(Comparator.naturalOrder()));
            } else if ("efficiency".equals(field)) {
                comparator = Comparator.comparingDouble(c -> {
                    WorkTypeBreakdown b = commitMetricsCalculator.calculate(c, settings).toWorkTypeBreakdown();
                    int total = b.totalActiveLines();
                    if (total == 0) return 100.0;
                    int productive = b.newWorkLines() + b.refactorLines() + b.helpOthersLines();
                    return (productive * 100.0) / total;
                });
            } else {
                // Default to date
                comparator = Comparator.comparing(Commit::getAuthorDate,
                        Comparator.nullsLast(Comparator.naturalOrder()));
            }

            if (sort.getDirection() == SortDirection.DESC) {
                comparator = comparator.reversed();
            }
        } else {
            // Default sort: authorDate DESC
            comparator = Comparator.comparing(Commit::getAuthorDate, Comparator.nullsLast(Comparator.naturalOrder()))
                    .reversed();
        }

        List<Commit> sorted = commits.stream().sorted(comparator).toList();

        // Pagination
        PageCriteria pageCriteria = request.getPage();
        if (pageCriteria == null) {
            pageCriteria = PageCriteria.builder().page(0).size(20).build();
        }
        int page = pageCriteria.getPage();
        int size = pageCriteria.getSize();

        int from = page * size;
        int to = Math.min(from + size, sorted.size());

        List<Commit> pageContent;
        if (from >= sorted.size()) {
            pageContent = List.of();
        } else {
            pageContent = sorted.subList(from, to);
        }

        List<Map<String, Object>> rows = pageContent.stream()
                .map(c -> mapToRow(c, settings))
                .collect(Collectors.toList());

        return TableWidgetData.builder()
                .rows(rows)
                .total(sorted.size())
                .columns(getColumns())
                .build();
    }

    private Map<String, Object> mapToRow(Commit commit, DevelopmentAnalysisSettingsSnapshot settings) {
        Map<String, Object> row = new HashMap<>();
        row.put(TableColumnKey.ID.getKey(), commit.getId() != null ? commit.getId().value() : "");
        row.put(TableColumnKey.SHORT_SHA.getKey(), commit.shortSha() != null ? commit.shortSha() : "");
        row.put(TableColumnKey.MESSAGE.getKey(), commit.getMessage() != null ? commit.getMessage() : "");
        String authorDisplay = "";
        if (commit.getAuthor() != null) {
            authorDisplay = StringUtils.isNotBlank(commit.getAuthor().name())
                    ? commit.getAuthor().name()
                    : (commit.getAuthor().email() != null ? commit.getAuthor().email() : "");
        }
        row.put(TableColumnKey.AUTHOR.getKey(), authorDisplay);
        row.put(TableColumnKey.DATE.getKey(), commit.getAuthorDate() != null ? commit.getAuthorDate().toString() : "");
        row.put(TableColumnKey.FILES.getKey(), commit.fileCount());

        GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
        WorkTypeBreakdown breakdown = metrics.toWorkTypeBreakdown();
        double score = calculateContributionScore(breakdown, settings);

        row.put(TableColumnKey.IMPACT.getKey(), score);
        row.put(TableColumnKey.ADDITIONS.getKey(), metrics.linesAdded());
        row.put(TableColumnKey.DELETIONS.getKey(), metrics.linesDeleted());
        row.put(TableColumnKey.WORK_TYPE.getKey(), breakdown);

        // Requested detailed metrics (Refactor, Help, Churn, Other, Edit, Deleted, Net)
        row.put(TableColumnKey.REFACTOR.getKey(), breakdown.refactorLines());
        row.put(TableColumnKey.HELP.getKey(), breakdown.helpOthersLines());
        row.put(TableColumnKey.CHURN.getKey(), breakdown.churnLines());
        row.put(TableColumnKey.OTHER.getKey(), breakdown.newWorkLines()); // Mapped New Work -> Other
        row.put(TableColumnKey.EDIT.getKey(), metrics.linesEdited());
        row.put(TableColumnKey.NET.getKey(), metrics.linesAdded() - metrics.linesDeleted());

        return row;
    }

    private double calculateContributionScore(WorkTypeBreakdown breakdown, DevelopmentAnalysisSettingsSnapshot settings) {
        return (breakdown.newWorkLines() * settings.newWorkMultiplier())
                + (breakdown.refactorLines() * settings.refactorMultiplier())
                + (breakdown.churnLines() * settings.churnMultiplier())
                + (breakdown.helpOthersLines() * settings.helpOthersMultiplier());
    }

    private List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                column(TableColumnKey.SHORT_SHA.getLabel(), TableColumnKey.SHORT_SHA, false),
                column(TableColumnKey.MESSAGE.getLabel(), TableColumnKey.MESSAGE, true),
                column(TableColumnKey.AUTHOR.getLabel(), TableColumnKey.AUTHOR, true),
                column(TableColumnKey.DATE.getLabel(), TableColumnKey.DATE, true),
                column(TableColumnKey.IMPACT.getLabel(), TableColumnKey.IMPACT, true),
                column(TableColumnKey.FILES.getLabel(), TableColumnKey.FILES, true),
                // Detailed Work Type Columns
                column(TableColumnKey.REFACTOR.getLabel(), TableColumnKey.REFACTOR, true),
                column(TableColumnKey.HELP.getLabel(), TableColumnKey.HELP, true),
                column(TableColumnKey.CHURN.getLabel(), TableColumnKey.CHURN, true),
                column(TableColumnKey.OTHER.getLabel(), TableColumnKey.OTHER, true),
                column(TableColumnKey.EDIT.getLabel(), TableColumnKey.EDIT, true),
                column(TableColumnKey.ADDITIONS.getLabel(), TableColumnKey.ADDITIONS, true),
                column(TableColumnKey.DELETIONS.getLabel(), TableColumnKey.DELETIONS, true),
                column(TableColumnKey.NET.getLabel(), TableColumnKey.NET, true),
                // Keep generic WorkType for backwards compatibility or visual bar
                column(TableColumnKey.WORK_TYPE.getLabel(), TableColumnKey.WORK_TYPE, true));
    }

    private TableWidgetData.ColumnDef column(String title, TableColumnKey key, boolean sortable) {
        return TableWidgetData.ColumnDef.builder()
                .title(title)
                .dataIndex(key.getKey())
                .key(key.getKey())
                .sorter(sortable)
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.GIT_COMMIT_LIST.getTitle())
                .description(GitWidgetType.GIT_COMMIT_LIST.getDescription())
                .build();
    }
}
