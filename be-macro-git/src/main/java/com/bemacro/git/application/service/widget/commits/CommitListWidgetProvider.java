package com.bemacro.git.application.service.widget.commits;

import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.valueobject.constants.TableColumnKey;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.domain.SortDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.PageCriteria;
import com.bemacro.widget.model.request.SortCriteria;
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
public class CommitListWidgetProvider extends AbstractGitWidgetProvider<TableWidgetData> {

    private static final String SORT_FIELD_CONTRIBUTION_SCORE = "contributionScore";
    private static final String VALUE_UNKNOWN = "UNKNOWN";

    public CommitListWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository) {
        super(commitRepository, pullRequestRepository, analysisRepository);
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

        Comparator<Commit> comparator;
        SortCriteria sort = request.getSort();

        if (sort != null && SORT_FIELD_CONTRIBUTION_SCORE.equals(sort.getField())) {
            comparator = Comparator
                    .comparingDouble(c -> c.hasComputedMetrics() ? c.getComputedMetrics().contributionScore() : 0.0);
            if (sort.getDirection() == SortDirection.DESC) {
                comparator = comparator.reversed();
            }
        } else {
            // Default sort: authorDate DESC
            comparator = Comparator.comparing(Commit::getAuthorDate, Comparator.nullsLast(Comparator.naturalOrder()))
                    .reversed();
        }

        List<Commit> sorted = commits.stream().sorted(comparator).toList();

        // Pagination (request.getPage() may be null when not bound from query)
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
                .map(this::mapToRow)
                .collect(Collectors.toList());

        return TableWidgetData.builder()
                .rows(rows)
                .total(sorted.size())
                .columns(getColumns())
                .build();
    }

    private Map<String, Object> mapToRow(Commit commit) {
        Map<String, Object> row = new HashMap<>();
        row.put(TableColumnKey.ID.getKey(), commit.getId() != null ? commit.getId().value() : "");
        row.put(TableColumnKey.SHORT_SHA.getKey(), commit.shortSha() != null ? commit.shortSha() : "");
        row.put(TableColumnKey.MESSAGE.getKey(), commit.getMessage() != null ? commit.getMessage() : "");
        String authorDisplay = "";
        if (commit.getAuthor() != null) {
            authorDisplay = commit.getAuthor().name() != null && !commit.getAuthor().name().isBlank()
                    ? commit.getAuthor().name() : (commit.getAuthor().email() != null ? commit.getAuthor().email() : "");
        }
        row.put(TableColumnKey.AUTHOR.getKey(), authorDisplay);
        row.put(TableColumnKey.DATE.getKey(), commit.getAuthorDate() != null ? commit.getAuthorDate().toString() : "");
        row.put(TableColumnKey.FILES.getKey(), commit.fileCount());

        if (commit.hasComputedMetrics()) {
            row.put(TableColumnKey.IMPACT.getKey(), commit.getComputedMetrics().contributionScore());
            row.put(TableColumnKey.ADDITIONS.getKey(), commit.getComputedMetrics().totalAdditions());
            row.put(TableColumnKey.DELETIONS.getKey(), commit.getComputedMetrics().totalDeletions());
            row.put(TableColumnKey.WORK_TYPE.getKey(),
                    commit.getComputedMetrics().workTypeBreakdown().dominantWorkType().getLabel());
        } else {
            row.put(TableColumnKey.IMPACT.getKey(), 0);
            row.put(TableColumnKey.ADDITIONS.getKey(), commit.totalNewLines());
            row.put(TableColumnKey.DELETIONS.getKey(), commit.totalDeletedLines());
            row.put(TableColumnKey.WORK_TYPE.getKey(), VALUE_UNKNOWN);
        }

        return row;
    }

    private List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                column(TableColumnKey.SHORT_SHA.getLabel(), TableColumnKey.SHORT_SHA, false),
                column(TableColumnKey.MESSAGE.getLabel(), TableColumnKey.MESSAGE, true),
                column(TableColumnKey.AUTHOR.getLabel(), TableColumnKey.AUTHOR, true),
                column(TableColumnKey.DATE.getLabel(), TableColumnKey.DATE, true),
                column(TableColumnKey.IMPACT.getLabel(), TableColumnKey.IMPACT, true),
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
                .title(GitWidgetType.GIT_COMMIT_LIST.getTitle())
                .description(GitWidgetType.GIT_COMMIT_LIST.getDescription())
                .build();
    }
}
