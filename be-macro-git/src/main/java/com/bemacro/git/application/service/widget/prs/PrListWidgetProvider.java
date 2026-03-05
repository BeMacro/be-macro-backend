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
import com.bemacro.git.domain.valueobject.constants.WorkType;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.integration.core.presentation.model.PullRequestState;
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
        try {
            return getDataInternal(request);
        } catch (Exception e) {
            log.error("Error building PR list widget for analysis {}", request.getAnalysisId(), e);
            return TableWidgetData.builder()
                    .rows(List.of())
                    .total(0)
                    .columns(getColumns())
                    .build();
        }
    }

    private TableWidgetData getDataInternal(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request);

        // Apply filters
        prs = applyFilters(prs, request);

        // Apply sorting
        Comparator<PullRequest> comparator = buildComparator(request.getSort());
        List<PullRequest> sorted = prs.stream().sorted(comparator).toList();

        // Pagination
        PageCriteria pageCriteria = request.getPage();
        if (pageCriteria == null) {
            pageCriteria = PageCriteria.builder().page(0).size(20).build();
        }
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

    private List<PullRequest> applyFilters(List<PullRequest> prs, WidgetRequest request) {
        if (request.getFilters() == null || request.getFilters().isEmpty()) {
            return prs;
        }

        Map<String, Object> filters = request.getFilters();

        // Filter: ids (from other widgets like work type breakdown)
        Set<String> prIdSet = extractIdsFilter(filters);
        if (CollectionUtils.isNotEmpty(prIdSet)) {
            prs = prs.stream()
                    .filter(pr -> pr.getId() != null && prIdSet.contains(pr.getId().toString()))
                    .toList();
        }

        // Filter: workType (dominant work type from pre-computed metrics)
        String workTypeFilter = extractWorkTypeFilter(filters);
        if (StringUtils.isNotBlank(workTypeFilter)) {
            prs = prs.stream()
                    .filter(pr -> {
                        if (!pr.hasComputedMetrics()) return false;
                        WorkTypeBreakdown breakdown = pr.getComputedMetrics().aggregatedWorkType();
                        if (breakdown == null) return false;
                        WorkType dominant = breakdown.dominantWorkType();
                        return dominant.name().equalsIgnoreCase(workTypeFilter)
                                || dominant.getLabel().equalsIgnoreCase(workTypeFilter);
                    })
                    .toList();
        }

        // Filter: size (PR size category from pre-computed metrics)
        String sizeFilter = extractStringFilter(filters, "size");
        if (StringUtils.isNotBlank(sizeFilter)) {
            prs = prs.stream()
                    .filter(pr -> {
                        if (!pr.hasComputedMetrics()) return false;
                        PrSizeCategory sizeCategory = pr.getComputedMetrics().sizeCategory();
                        return sizeCategory != null && sizeCategory.name().equalsIgnoreCase(sizeFilter);
                    })
                    .toList();
        }

        // Filter: state (MERGED, OPEN, CLOSED)
        String stateFilter = extractStringFilter(filters, "state");
        if (StringUtils.isNotBlank(stateFilter)) {
            prs = prs.stream()
                    .filter(pr -> {
                        try {
                            PullRequestState targetState = PullRequestState.valueOf(stateFilter.toUpperCase());
                            return pr.getState() == targetState;
                        } catch (IllegalArgumentException e) {
                            return false;
                        }
                    })
                    .toList();
        }

        // Filter: firstPassApproval (boolean)
        Boolean firstPassApprovalFilter = extractBooleanFilter(filters, "firstPassApproval");
        if (firstPassApprovalFilter != null) {
            prs = prs.stream()
                    .filter(pr -> {
                        if (!pr.hasComputedMetrics()) return false;
                        return pr.getComputedMetrics().firstPassApproval() == firstPassApprovalFilter;
                    })
                    .toList();
        }

        // Filter: minCycleTime / maxCycleTime (hours)
        Double minCycleTime = extractDoubleFilter(filters, "minCycleTime");
        Double maxCycleTime = extractDoubleFilter(filters, "maxCycleTime");
        if (minCycleTime != null || maxCycleTime != null) {
            prs = prs.stream()
                    .filter(pr -> {
                        if (!pr.hasComputedMetrics()) return false;
                        Double cycleTime = pr.getComputedMetrics().timeToMergeHours();
                        if (cycleTime == null) return false;
                        if (minCycleTime != null && cycleTime < minCycleTime) return false;
                        if (maxCycleTime != null && cycleTime > maxCycleTime) return false;
                        return true;
                    })
                    .toList();
        }

        // Filter: isDraft (boolean)
        Boolean isDraftFilter = extractBooleanFilter(filters, "isDraft");
        if (isDraftFilter != null) {
            prs = prs.stream()
                    .filter(pr -> pr.isDraft() == isDraftFilter)
                    .toList();
        }

        // Filter: isQuickFix (boolean)
        Boolean isQuickFixFilter = extractBooleanFilter(filters, "isQuickFix");
        if (isQuickFixFilter != null) {
            prs = prs.stream()
                    .filter(pr -> {
                        Boolean quickFix = pr.getIsQuickFix();
                        return quickFix != null && quickFix == isQuickFixFilter;
                    })
                    .toList();
        }

        // Filter: hasBottlenecks (boolean)
        Boolean hasBottlenecksFilter = extractBooleanFilter(filters, "hasBottlenecks");
        if (hasBottlenecksFilter != null) {
            prs = prs.stream()
                    .filter(pr -> {
                        boolean hasBottlenecks = CollectionUtils.isNotEmpty(pr.getBottlenecks());
                        return hasBottlenecks == hasBottlenecksFilter;
                    })
                    .toList();
        }

        return prs;
    }

    private Comparator<PullRequest> buildComparator(SortCriteria sort) {
        // Default sort: createdAt DESC
        Comparator<PullRequest> comparator = Comparator
                .comparing(PullRequest::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                .reversed();

        if (sort != null && sort.getField() != null) {
            String field = sort.getField();

            if ("cycleTime".equals(field) || TableColumnKey.CYCLE_TIME.getKey().equals(field)) {
                comparator = Comparator.comparing(pr -> {
                    if (!pr.hasComputedMetrics()) return -1.0;
                    Double cycleTime = pr.getComputedMetrics().timeToMergeHours();
                    return cycleTime != null ? cycleTime : -1.0;
                });
            } else if ("timeToMerge".equals(field) || TableColumnKey.TIME_TO_MERGE.getKey().equals(field)) {
                comparator = Comparator.comparing(pr -> {
                    Long hours = pr.timeToMergeHours();
                    return hours != null ? hours : -1L;
                });
            } else if ("timeToFirstReview".equals(field) || "pickupTime".equals(field)) {
                comparator = Comparator.comparing(pr -> {
                    if (!pr.hasComputedMetrics()) return -1.0;
                    Double pickupTime = pr.getComputedMetrics().timeToFirstReviewHours();
                    return pickupTime != null ? pickupTime : -1.0;
                });
            } else if ("contributionScore".equals(field) || TableColumnKey.CONTRIBUTION_SCORE.getKey().equals(field)) {
                comparator = Comparator.comparingDouble(pr -> {
                    if (!pr.hasComputedMetrics()) return -1.0;
                    return pr.getComputedMetrics().contributionScore();
                });
            } else if ("size".equals(field) || TableColumnKey.SIZE.getKey().equals(field)) {
                comparator = Comparator.comparing(pr -> {
                    if (!pr.hasComputedMetrics()) return 0;
                    PrSizeCategory size = pr.getComputedMetrics().sizeCategory();
                    return size != null ? size.ordinal() : 0;
                });
            } else if ("reviewRounds".equals(field) || TableColumnKey.REVIEW_ROUNDS.getKey().equals(field)) {
                comparator = Comparator.comparingInt(PullRequest::countReviewRounds);
            } else if ("filesChanged".equals(field)) {
                comparator = Comparator.comparingInt(pr -> {
                    if (!pr.hasComputedMetrics()) return 0;
                    return pr.getComputedMetrics().filesChanged();
                });
            } else if ("commitCount".equals(field) || "commits".equals(field)) {
                comparator = Comparator.comparingInt(pr -> {
                    if (!pr.hasComputedMetrics()) return 0;
                    return pr.getComputedMetrics().commitCount();
                });
            } else if ("createdAt".equals(field) || TableColumnKey.CREATED_AT.getKey().equals(field)) {
                comparator = Comparator.comparing(PullRequest::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder()));
            } else if ("mergedAt".equals(field) || TableColumnKey.MERGED_AT.getKey().equals(field)) {
                comparator = Comparator.comparing(PullRequest::getMergedAt,
                        Comparator.nullsLast(Comparator.naturalOrder()));
            } else if ("number".equals(field) || TableColumnKey.NUMBER.getKey().equals(field)) {
                comparator = Comparator.comparingInt(PullRequest::getNumber);
            } else if ("title".equals(field) || TableColumnKey.TITLE.getKey().equals(field)) {
                comparator = Comparator.comparing(PullRequest::getTitle,
                        Comparator.nullsLast(Comparator.naturalOrder()));
            } else if ("author".equals(field) || TableColumnKey.AUTHOR.getKey().equals(field)) {
                comparator = Comparator.comparing(pr -> {
                    if (pr.getAuthor() == null) return "";
                    return pr.getAuthor().name() != null ? pr.getAuthor().name() : pr.getAuthor().email();
                }, Comparator.nullsLast(Comparator.naturalOrder()));
            }

            // Apply sort direction
            if (sort.getDirection() == SortDirection.DESC) {
                comparator = comparator.reversed();
            }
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
        if (filterVal instanceof Boolean) return (Boolean) filterVal;
        return Boolean.parseBoolean(filterVal.toString());
    }

    private Double extractDoubleFilter(Map<String, Object> filters, String key) {
        Object filterVal = filters.get(key);
        if (filterVal == null) return null;
        if (filterVal instanceof Number) return ((Number) filterVal).doubleValue();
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
                    : (pr.getAuthor().email() != null ? pr.getAuthor().email() : "");
        }
        row.put(TableColumnKey.AUTHOR.getKey(), authorDisplay);

        // State and dates
        row.put(TableColumnKey.STATE.getKey(), pr.getState().name());
        row.put(TableColumnKey.CREATED_AT.getKey(), pr.getCreatedAt() != null ? pr.getCreatedAt().toString() : null);
        row.put(TableColumnKey.MERGED_AT.getKey(), pr.getMergedAt() != null ? pr.getMergedAt().toString() : null);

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
            if (workType != null) {
                row.put(TableColumnKey.WORK_TYPE.getKey(), workType);
            }

            // Cycle time breakdown details
            if (pr.getComputedMetrics().cycleTimeBreakdown() != null) {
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

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.GIT_PR_LIST.getTitle())
                .description(GitWidgetType.GIT_PR_LIST.getDescription())
                .build();
    }
}
