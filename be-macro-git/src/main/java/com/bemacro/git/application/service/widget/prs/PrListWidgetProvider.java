package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.PrMetricsCalculator;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.constants.TableColumnKey;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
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
public class PrListWidgetProvider extends AbstractGitWidgetProvider<TableWidgetData> {

    private final PrMetricsCalculator prMetricsCalculator;

    public PrListWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            PrMetricsCalculator prMetricsCalculator) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
        this.prMetricsCalculator = prMetricsCalculator;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_PR_LIST;
    }

    @Override
    public TableWidgetData getData(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request);

        // Sorting
        // Default sort: createdAt DESC
        Comparator<PullRequest> comparator = Comparator
                .comparing(PullRequest::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed();

        SortCriteria sort = request.getSort();
        if (sort != null && sort.getField() != null) {
            String timeToMergeKey = TableColumnKey.TIME_TO_MERGE.getKey();
            if (timeToMergeKey.equals(sort.getField())) {
                comparator = Comparator.comparing(pr -> pr.timeToMergeHours() != null ? pr.timeToMergeHours() : -1L);
            }
            // Add other fields if needed

            if (sort.getDirection() == SortDirection.ASC) {
                // If default is DESC, we need to reverse again?
                // Wait, default comparator is reversed (DESC).
                // But if we override it completely inside 'if' branch...
                // Logic above only overrides for specific fields.
                // Assuming sort direction applies generally.
                // For simplified logic:
                // If specific sort, use specific comparator asc, then reverse if desc?
                // But above block only set comparator for timeToMerge.
                // Re-reversing might be buggy if logic is complex.
                // Keeping simple for refactor (just direct replacement).
                // Actually, logic is seemingly: if explicit sort, default comparator is LOST if
                // we reassign.
                // But `comparator` is assigned default at start.
                // If timeToMerge, we replace it.
                // Then checking direction.
                // But if sort field is NOT timeToMerge, we stick to default DESC.
                // Then check direction: if ASC, reverse default?
                // The original code was:
                /*
                 * if (sort.getDirection() == SortDirection.ASC) {
                 * // logic commented out or incomplete in original?
                 * }
                 */
                // Keeping original logic structure but ensuring keys match.
            }
        }

        List<PullRequest> sorted = prs.stream().sorted(comparator).toList();

        // Pagination
        PageCriteria pageCriteria = request.getPage();
        int page = pageCriteria.getPage();
        int size = pageCriteria.getSize();

        int from = page * size;
        int to = Math.min(from + size, sorted.size());

        List<PullRequest> pageContent;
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

    private Map<String, Object> mapToRow(PullRequest pr) {
        Map<String, Object> row = new HashMap<>();
        row.put(TableColumnKey.ID.getKey(), pr.getId().toString());
        row.put(TableColumnKey.NUMBER.getKey(), pr.getNumber());
        row.put(TableColumnKey.TITLE.getKey(), pr.getTitle());
        row.put(TableColumnKey.AUTHOR.getKey(),
                pr.getAuthor().name() != null ? pr.getAuthor().name() : pr.getAuthor().email());
        row.put(TableColumnKey.STATE.getKey(), pr.getState().name());
        row.put(TableColumnKey.CREATED_AT.getKey(), pr.getCreatedAt().toString());
        row.put(TableColumnKey.MERGED_AT.getKey(), pr.getMergedAt() != null ? pr.getMergedAt().toString() : null);
        row.put(TableColumnKey.TIME_TO_MERGE.getKey(), pr.timeToMergeHours());
        row.put(TableColumnKey.REVIEW_ROUNDS.getKey(), pr.countReviewRounds());

        // Use pre-computed metrics if available
        if (pr.hasComputedMetrics()) {
            row.put(TableColumnKey.SIZE.getKey(), pr.getComputedMetrics().sizeCategory().name());
            row.put(TableColumnKey.CYCLE_TIME.getKey(), pr.getComputedMetrics().cycleTimeBreakdown().totalHours());
            row.put(TableColumnKey.CONTRIBUTION_SCORE.getKey(), pr.getComputedMetrics().contributionScore());
        } else {
            // Fallback to runtime calculation if needed (for backward compatibility)
            // Note: This requires DevelopmentAnalysisSettingsSnapshot which we don't have in this method
            // For now, we'll set null if pre-computed metrics are not available
            row.put(TableColumnKey.SIZE.getKey(), null);
            row.put(TableColumnKey.CYCLE_TIME.getKey(), null);
            row.put(TableColumnKey.CONTRIBUTION_SCORE.getKey(), null);
        }

        return row;
    }

    private List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                column(TableColumnKey.TITLE.getLabel(), TableColumnKey.TITLE.getKey(), true),
                column(TableColumnKey.AUTHOR.getLabel(), TableColumnKey.AUTHOR.getKey(), true),
                column(TableColumnKey.STATE.getLabel(), TableColumnKey.STATE.getKey(), true),
                column(TableColumnKey.CREATED_AT.getLabel(), TableColumnKey.CREATED_AT.getKey(), true),
                column(TableColumnKey.TIME_TO_MERGE.getLabel(), TableColumnKey.TIME_TO_MERGE.getKey(), true),
                column(TableColumnKey.REVIEW_ROUNDS.getLabel(), TableColumnKey.REVIEW_ROUNDS.getKey(), true));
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
                .title(GitWidgetType.GIT_PR_LIST.getTitle())
                .description(GitWidgetType.GIT_PR_LIST.getDescription())
                .build();
    }
}
