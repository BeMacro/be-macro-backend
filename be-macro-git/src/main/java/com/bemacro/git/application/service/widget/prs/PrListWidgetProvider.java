package com.bemacro.git.application.service.widget.prs;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.PrMetricsCalculator;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.constants.TableColumnKey;
import com.bemacro.git.domain.valueobject.constants.WorkType;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.git.domain.valueobject.constants.PullRequestState;
import com.bemacro.widget.domain.valueobject.SortDirection;

import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.SortCriteria;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static java.util.Map.entry;

@Slf4j
@Component
public class PrListWidgetProvider extends AbstractGitWidgetProvider<TableWidgetData> {

    private final PrMetricsCalculator prMetricsCalculator;

    public PrListWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            PrMetricsCalculator prMetricsCalculator,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
        this.prMetricsCalculator = prMetricsCalculator;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_PR_LIST;
    }

    @Override
    public TableWidgetData getData(WidgetRequest request) {
        return executeSafely(request, () -> getDataInternal(request), () -> TableWidgetData.builder()
                .rows(List.of())
                .total(0)
                .columns(getColumns())
                .build());
    }

    private TableWidgetData getDataInternal(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request);

        // Apply filters
        prs = applyFilters(prs, request);

        // Apply sorting
        Comparator<PullRequest> comparator = buildComparator(request.getSort());
        List<PullRequest> sorted = prs.stream().sorted(comparator).toList();

        int total = sorted.size();
        List<PullRequest> paginatedItems = applyPagination(sorted, request.getPage());

        List<Map<String, Object>> rows = paginatedItems.stream()
                .map(this::mapToRow)
                .toList();

        return TableWidgetData.builder()
                .rows(rows)
                .total(total)
                .columns(getColumns())
                .build();
    }

    private List<PullRequest> applyFilters(List<PullRequest> prs, WidgetRequest request) {
        Map<String, Object> filters = request.getFilters();
        if (MapUtils.isEmpty(filters)) {
            return prs;
        }

        List<Predicate<PullRequest>> predicates = new ArrayList<>();

        // id set filter (from other widgets like work type breakdown)
        Set<String> prIdSet = extractIdsFilter(filters);
        if (CollectionUtils.isNotEmpty(prIdSet)) {
            predicates.add(pr -> Objects.nonNull(pr.getId()) && prIdSet.contains(pr.getId().toString()));
        }

        // workType: dominant work type from pre-computed metrics
        String workTypeFilter = extractWorkTypeFilter(filters);
        if (StringUtils.isNotBlank(workTypeFilter)) {
            predicates.add(pr -> {
                if (!pr.hasComputedMetrics()) return false;
                WorkTypeBreakdown breakdown = pr.getComputedMetrics().aggregatedWorkType();
                if (Objects.isNull(breakdown)) return false;
                WorkType dominant = breakdown.dominantWorkType();
                return dominant.name().equalsIgnoreCase(workTypeFilter)
                        || dominant.getLabel().equalsIgnoreCase(workTypeFilter);
            });
        }

        // size: PR size category from pre-computed metrics
        String sizeFilter = extractStringFilter(filters, "size");
        if (StringUtils.isNotBlank(sizeFilter)) {
            predicates.add(pr -> pr.hasComputedMetrics()
                    && Objects.nonNull(pr.getComputedMetrics().sizeCategory())
                    && pr.getComputedMetrics().sizeCategory().name().equalsIgnoreCase(sizeFilter));
        }

        // state (MERGED, OPEN, CLOSED)
        String stateFilter = extractStringFilter(filters, "state");
        if (StringUtils.isNotBlank(stateFilter)) {
            try {
                PullRequestState targetState = PullRequestState.valueOf(stateFilter.toUpperCase());
                predicates.add(pr -> pr.getState() == targetState);
            } catch (IllegalArgumentException e) {
                // invalid state filter — matches nothing
                predicates.add(pr -> false);
            }
        }

        // firstPassApproval (boolean, from computed metrics)
        Boolean firstPassApprovalFilter = extractBooleanFilter(filters, "firstPassApproval");
        if (firstPassApprovalFilter != null) {
            predicates.add(pr -> pr.hasComputedMetrics()
                    && pr.getComputedMetrics().firstPassApproval() == firstPassApprovalFilter);
        }

        // minCycleTime / maxCycleTime (hours, from computed metrics)
        Double minCycleTime = extractDoubleFilter(filters, "minCycleTime");
        Double maxCycleTime = extractDoubleFilter(filters, "maxCycleTime");
        if (minCycleTime != null || maxCycleTime != null) {
            predicates.add(pr -> {
                if (!pr.hasComputedMetrics()) return false;
                Double cycleTime = pr.getComputedMetrics().timeToMergeHours();
                if (Objects.isNull(cycleTime)) return false;
                if (minCycleTime != null && cycleTime < minCycleTime) return false;
                if (maxCycleTime != null && cycleTime > maxCycleTime) return false;
                return true;
            });
        }

        // isDraft (boolean)
        Boolean isDraftFilter = extractBooleanFilter(filters, "isDraft");
        if (isDraftFilter != null) {
            predicates.add(pr -> pr.isDraft() == isDraftFilter);
        }

        // isQuickFix (boolean, may be null when not yet classified)
        Boolean isQuickFixFilter = extractBooleanFilter(filters, "isQuickFix");
        if (isQuickFixFilter != null) {
            predicates.add(pr -> {
                Boolean quickFix = pr.getIsQuickFix();
                return Objects.nonNull(quickFix) && quickFix == isQuickFixFilter;
            });
        }

        // hasBottlenecks (boolean)
        Boolean hasBottlenecksFilter = extractBooleanFilter(filters, "hasBottlenecks");
        if (hasBottlenecksFilter != null) {
            predicates.add(pr -> CollectionUtils.isNotEmpty(pr.getBottlenecks()) == hasBottlenecksFilter);
        }

        if (predicates.isEmpty()) {
            return prs;
        }

        Predicate<PullRequest> combined = predicates.stream().reduce(pr -> true, Predicate::and);
        return prs.stream().filter(combined).toList();
    }

    // Aliases for sort fields that share a comparator under different names.
    private static final Map<String, String> SORT_ALIASES = Map.of(
            "pickupTime", "timeToFirstReview",
            "commits", "commitCount");

    // Registry of sort field -> comparator. PRs without computed metrics sort to the
    // bottom (negative values / 0) for metric-backed fields, matching original behavior.
    private static final Map<String, Comparator<PullRequest>> SORTS = Map.ofEntries(
            entry("createdAt", Comparator.comparing(PullRequest::getCreatedAt,
                    Comparator.nullsLast(Comparator.naturalOrder()))),
            entry("mergedAt", Comparator.comparing(PullRequest::getMergedAt,
                    Comparator.nullsLast(Comparator.naturalOrder()))),
            entry("number", Comparator.comparingInt(PullRequest::getNumber)),
            entry("title", Comparator.comparing(PullRequest::getTitle,
                    Comparator.nullsLast(Comparator.naturalOrder()))),
            entry("author", Comparator.comparing(pr -> {
                if (Objects.isNull(pr.getAuthor())) return "";
                return Objects.nonNull(pr.getAuthor().name()) ? pr.getAuthor().name() : pr.getAuthor().email();
            }, Comparator.nullsLast(Comparator.naturalOrder()))),
            entry("timeToMerge", Comparator.comparing(pr -> {
                Long hours = pr.timeToMergeHours();
                return Objects.nonNull(hours) ? hours : -1L;
            })),
            entry("reviewRounds", Comparator.comparingInt(PullRequest::countReviewRounds)),
            entry("cycleTime", Comparator.comparingDouble(pr -> {
                if (!pr.hasComputedMetrics()) return -1.0;
                Double cycleTime = pr.getComputedMetrics().timeToMergeHours();
                return Objects.nonNull(cycleTime) ? cycleTime : -1.0;
            })),
            entry("timeToFirstReview", Comparator.comparingDouble(pr -> {
                if (!pr.hasComputedMetrics()) return -1.0;
                Double pickupTime = pr.getComputedMetrics().timeToFirstReviewHours();
                return Objects.nonNull(pickupTime) ? pickupTime : -1.0;
            })),
            entry("contributionScore", Comparator.comparingDouble(pr -> {
                if (!pr.hasComputedMetrics()) return -1.0;
                return pr.getComputedMetrics().contributionScore();
            })),
            entry("size", Comparator.comparingInt(pr -> {
                if (!pr.hasComputedMetrics()) return 0;
                PrSizeCategory size = pr.getComputedMetrics().sizeCategory();
                return Objects.nonNull(size) ? size.ordinal() : 0;
            })),
            entry("filesChanged", Comparator.comparingInt(pr -> {
                if (!pr.hasComputedMetrics()) return 0;
                return pr.getComputedMetrics().filesChanged();
            })),
            entry("commitCount", Comparator.comparingInt(pr -> {
                if (!pr.hasComputedMetrics()) return 0;
                return pr.getComputedMetrics().commitCount();
            })));

    private Comparator<PullRequest> buildComparator(SortCriteria sort) {
        // Default sort: createdAt DESC
        if (Objects.isNull(sort) || Objects.isNull(sort.getField())) {
            return SORTS.get("createdAt").reversed();
        }

        String field = SORT_ALIASES.getOrDefault(sort.getField(), sort.getField());
        Comparator<PullRequest> comparator = SORTS.getOrDefault(field, SORTS.get("createdAt"));

        if (sort.getDirection() == SortDirection.DESC) {
            comparator = comparator.reversed();
        }
        return comparator;
    }

    private Set<String> extractIdsFilter(Map<String, Object> filters) {
        Object idsFilter = filters.get("ids");
        if (idsFilter == null) {
            return Set.of();
        }

        if (idsFilter instanceof List<?> idList) {
            return idList.stream()
                    .map(Object::toString)
                    .collect(Collectors.toSet());
        }

        if (StringUtils.isNotBlank(idsFilter.toString())) {
            return java.util.Arrays.stream(idsFilter.toString().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toSet());
        }

        return Set.of();
    }

    private String extractWorkTypeFilter(Map<String, Object> filters) {
        Object filterVal = filters.get("workType");
        if (filterVal == null) {
            filterVal = filters.get("work_type");
        }
        return filterVal != null ? filterVal.toString().trim() : null;
    }

    private String extractStringFilter(Map<String, Object> filters, String key) {
        Object filterVal = filters.get(key);
        return filterVal != null && StringUtils.isNotBlank(filterVal.toString())
                ? filterVal.toString().trim()
                : null;
    }

    private Boolean extractBooleanFilter(Map<String, Object> filters, String key) {
        Object filterVal = filters.get(key);
        if (filterVal == null) return null;
        if (filterVal instanceof Boolean bool) return bool;
        return Boolean.parseBoolean(filterVal.toString());
    }

    private Double extractDoubleFilter(Map<String, Object> filters, String key) {
        Object filterVal = filters.get(key);
        if (filterVal == null) return null;
        if (filterVal instanceof Number number) return number.doubleValue();
        try {
            return Double.parseDouble(filterVal.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Map<String, Object> mapToRow(PullRequest pr) {
        Map<String, Object> row = new HashMap<>();

        // Basic PR info
        row.put(TableColumnKey.ID.getKey(), pr.getId().toString());
        row.put(TableColumnKey.NUMBER.getKey(), pr.getNumber());
        row.put(TableColumnKey.TITLE.getKey(), pr.getTitle());

        // Author
        String authorDisplay = "";
        if (pr.getAuthor() != null) {
            authorDisplay = StringUtils.isNotBlank(pr.getAuthor().name())
                    ? pr.getAuthor().name()
                    : (Objects.nonNull(pr.getAuthor().email()) ? pr.getAuthor().email() : "");
        }
        row.put(TableColumnKey.AUTHOR.getKey(), authorDisplay);

        // State and dates
        row.put(TableColumnKey.STATE.getKey(), pr.getState().name());
        row.put(TableColumnKey.CREATED_AT.getKey(), Objects.nonNull(pr.getCreatedAt()) ? pr.getCreatedAt().toString() : null);
        row.put(TableColumnKey.MERGED_AT.getKey(), Objects.nonNull(pr.getMergedAt()) ? pr.getMergedAt().toString() : null);

        // Basic PR metrics (available without pre-computed metrics)
        row.put(TableColumnKey.TIME_TO_MERGE.getKey(), pr.timeToMergeHours());
        row.put(TableColumnKey.REVIEW_ROUNDS.getKey(), pr.countReviewRounds());

        // Pre-computed metrics
        if (pr.hasComputedMetrics()) {
            row.put(TableColumnKey.SIZE.getKey(), pr.getComputedMetrics().sizeCategory().name());
            row.put(TableColumnKey.CYCLE_TIME.getKey(), pr.getComputedMetrics().timeToMergeHours());
            row.put(TableColumnKey.CONTRIBUTION_SCORE.getKey(), pr.getComputedMetrics().contributionScore());
            row.put("filesChanged", pr.getComputedMetrics().filesChanged());
            row.put("commitCount", pr.getComputedMetrics().commitCount());
            row.put("firstPassApproval", pr.getComputedMetrics().firstPassApproval());
            row.put("timeToFirstReview", pr.getComputedMetrics().timeToFirstReviewHours());
            row.put("totalAdditions", pr.getComputedMetrics().totalAdditions());
            row.put("totalDeletions", pr.getComputedMetrics().totalDeletions());
            row.put("netLines", pr.getComputedMetrics().netLinesChanged());

            // Work type breakdown
            WorkTypeBreakdown workType = pr.getComputedMetrics().aggregatedWorkType();
            if (Objects.nonNull(workType)) {
                row.put(TableColumnKey.WORK_TYPE.getKey(), workType);
            }

            // Cycle time breakdown details
            if (Objects.nonNull(pr.getComputedMetrics().cycleTimeBreakdown())) {
                row.put("codingTime", pr.getComputedMetrics().cycleTimeBreakdown().codingHours());
                row.put("pickupTime", pr.getComputedMetrics().cycleTimeBreakdown().pickupHours());
                row.put("reviewTime", pr.getComputedMetrics().cycleTimeBreakdown().reviewHours());
                row.put("mergeTime", pr.getComputedMetrics().cycleTimeBreakdown().mergeHours());
            }
        } else {
            row.put(TableColumnKey.SIZE.getKey(), null);
            row.put(TableColumnKey.CYCLE_TIME.getKey(), null);
            row.put(TableColumnKey.CONTRIBUTION_SCORE.getKey(), null);
            row.put("filesChanged", null);
            row.put("commitCount", null);
            row.put("firstPassApproval", null);
            row.put("timeToFirstReview", pr.timeToFirstReviewHours());
            row.put("totalAdditions", null);
            row.put("totalDeletions", null);
            row.put("netLines", null);
            row.put(TableColumnKey.WORK_TYPE.getKey(), null);
        }

        // PR flags and bottlenecks
        row.put("isDraft", pr.isDraft());
        row.put("isRevert", pr.isRevert());
        row.put("isQuickFix", pr.getIsQuickFix());
        row.put("hasBottlenecks", CollectionUtils.isNotEmpty(pr.getBottlenecks()));
        row.put("bottlenecks", pr.getBottlenecks());

        return row;
    }

    private List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                // Basic info
                column(TableColumnKey.NUMBER.getLabel(), TableColumnKey.NUMBER.getKey(), true),
                column(TableColumnKey.TITLE.getLabel(), TableColumnKey.TITLE.getKey(), true),
                column(TableColumnKey.AUTHOR.getLabel(), TableColumnKey.AUTHOR.getKey(), true),
                column(TableColumnKey.STATE.getLabel(), TableColumnKey.STATE.getKey(), true),

                // PR-specific metrics
                column(TableColumnKey.SIZE.getLabel(), TableColumnKey.SIZE.getKey(), true),
                column(TableColumnKey.CYCLE_TIME.getLabel(), TableColumnKey.CYCLE_TIME.getKey(), true),
                column("Time to First Review (h)", "timeToFirstReview", true),
                column(TableColumnKey.REVIEW_ROUNDS.getLabel(), TableColumnKey.REVIEW_ROUNDS.getKey(), true),
                column("First Pass", "firstPassApproval", true),

                // Contribution metrics
                column(TableColumnKey.CONTRIBUTION_SCORE.getLabel(), TableColumnKey.CONTRIBUTION_SCORE.getKey(), true),
                column(TableColumnKey.WORK_TYPE.getLabel(), TableColumnKey.WORK_TYPE.getKey(), false),

                // Size metrics
                column("Files", "filesChanged", true),
                column("Commits", "commitCount", true),
                column("Additions", "totalAdditions", true),
                column("Deletions", "totalDeletions", true),
                column("Net Lines", "netLines", true),

                // Cycle time breakdown (detailed)
                column("Coding Time (h)", "codingTime", true),
                column("Pickup Time (h)", "pickupTime", true),
                column("Review Time (h)", "reviewTime", true),
                column("Merge Time (h)", "mergeTime", true),

                // Dates
                column(TableColumnKey.CREATED_AT.getLabel(), TableColumnKey.CREATED_AT.getKey(), true),
                column(TableColumnKey.MERGED_AT.getLabel(), TableColumnKey.MERGED_AT.getKey(), true));
    }

    private TableWidgetData.ColumnDef column(String title, String key, boolean sortable) {
        return TableWidgetData.ColumnDef.builder()
                .title(title)
                .dataIndex(key)
                .key(key)
                .sorter(sortable)
                .build();
    }

}
