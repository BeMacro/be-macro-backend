package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.SortDirection;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.WidgetProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Base class for specification widget providers.
 * Provides common functionality for fetching items and applying filters.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@RequiredArgsConstructor
public abstract class AbstractSpecificationWidgetProvider<T extends WidgetData>
        implements WidgetProvider<T, SpecificationWidgetRequest> {

    protected final SpecificationItemRepository itemRepository;
    protected final SpecificationAnalysisRepository analysisRepository;

    @Override
    public Class<SpecificationWidgetRequest> getRequestClass() {
        return SpecificationWidgetRequest.class;
    }

    /**
     * Fetches all specification items for the analysis in the request.
     */
    protected List<SpecificationItem> fetchItems(SpecificationWidgetRequest request) {
        validateRequest(request);
        List<SpecificationItem> items = itemRepository.findByAnalysisId(request.getAnalysisId());
        log.debug("fetchItems analysis={} -> {} items", request.getAnalysisId(), items.size());
        return items;
    }

    /**
     * Fetches items with filters applied.
     */
    protected List<SpecificationItem> fetchItemsWithFilters(SpecificationWidgetRequest request) {
        List<SpecificationItem> items = fetchItems(request);
        return applyFilters(items, request);
    }

    /**
     * Gets the analysis configuration.
     */
    protected SpecificationAnalysis getAnalysis(UUID analysisId) {
        return analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));
    }

    /**
     * Validates the request has required fields.
     */
    protected void validateRequest(SpecificationWidgetRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request cannot be null");
        }
        if (request.getAnalysisId() == null) {
            throw new IllegalArgumentException("Analysis ID is required");
        }
    }

    /**
     * Applies filters from the request to the items list.
     */
    protected List<SpecificationItem> applyFilters(List<SpecificationItem> items, SpecificationWidgetRequest request) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        if (request.getFilters() == null || request.getFilters().isEmpty()) {
            return items;
        }

        Map<String, Object> filters = request.getFilters();
        return items.stream()
                .filter(item -> matchesPhaseFilter(item, filters))
                .filter(item -> matchesTypeFilter(item, filters))
                .filter(item -> matchesStateFilter(item, filters))
                .filter(item -> matchesAssigneeFilter(item, filters))
                .filter(item -> matchesDefectFilter(item, filters))
                .filter(item -> matchesSearchQuery(item, filters))
                .collect(Collectors.toList());
    }

    /**
     * Applies sorting to the items list.
     */
    protected List<SpecificationItem> applySorting(List<SpecificationItem> items, SpecificationWidgetRequest request) {
        if (items == null || items.isEmpty()) {
            return items;
        }
        if (request.getSort() == null || StringUtils.isBlank(request.getSort().getField())) {
            // Default sort by updatedAt desc
            return items.stream()
                    .sorted(Comparator.comparing(
                            SpecificationItem::getUpdatedAt,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .collect(Collectors.toList());
        }

        String field = request.getSort().getField();
        boolean asc = SortDirection.ASC == request.getSort().getDirection();

        Comparator<SpecificationItem> comparator = getComparator(field);
        if (!asc) {
            comparator = comparator.reversed();
        }

        return items.stream().sorted(comparator).collect(Collectors.toList());
    }

    /**
     * Applies pagination to the items list.
     */
    protected List<SpecificationItem> applyPagination(List<SpecificationItem> items, SpecificationWidgetRequest request) {
        if (items == null || items.isEmpty()) {
            return items;
        }
        if (request.getPage() == null) {
            return items;
        }

        int page = request.getPage().getPage();
        int size = request.getPage().getSize();

        int skip = page * size;
        if (skip >= items.size()) {
            return List.of();
        }

        return items.stream()
                .skip(skip)
                .limit(size)
                .collect(Collectors.toList());
    }

    // === Filter Matchers ===

    private boolean matchesPhaseFilter(SpecificationItem item, Map<String, Object> filters) {
        Object phase = filters.get("phase");
        if (phase == null) return true;
        return phase.toString().equalsIgnoreCase(item.getPhase());
    }

    private boolean matchesTypeFilter(SpecificationItem item, Map<String, Object> filters) {
        Object type = filters.get("type");
        if (type == null) return true;
        if (type instanceof Collection<?> types) {
            return types.stream().anyMatch(t -> t.toString().equalsIgnoreCase(item.getType()));
        }
        return type.toString().equalsIgnoreCase(item.getType());
    }

    private boolean matchesStateFilter(SpecificationItem item, Map<String, Object> filters) {
        Object state = filters.get("state");
        if (state == null) return true;
        if (state instanceof Collection<?> states) {
            return states.stream().anyMatch(s -> s.toString().equalsIgnoreCase(item.getState()));
        }
        return state.toString().equalsIgnoreCase(item.getState());
    }

    private boolean matchesAssigneeFilter(SpecificationItem item, Map<String, Object> filters) {
        Object assignee = filters.get("assignee");
        if (assignee == null) return true;
        if (item.getAssignee() == null) return false;
        return item.getAssignee().toLowerCase().contains(assignee.toString().toLowerCase());
    }

    private boolean matchesDefectFilter(SpecificationItem item, Map<String, Object> filters) {
        Object isDefect = filters.get("isDefect");
        if (isDefect == null) return true;
        boolean defectFilter = Boolean.parseBoolean(isDefect.toString());
        return item.isDefect() == defectFilter;
    }

    private boolean matchesSearchQuery(SpecificationItem item, Map<String, Object> filters) {
        Object query = filters.get("searchQuery");
        if (query == null || query.toString().isBlank()) return true;
        String search = query.toString().toLowerCase();
        return (item.getKey() != null && item.getKey().toLowerCase().contains(search)) ||
                (item.getTitle() != null && item.getTitle().toLowerCase().contains(search));
    }

    // === Sorting Comparators ===

    private Comparator<SpecificationItem> getComparator(String field) {
        return switch (field.toLowerCase()) {
            case "key" -> Comparator.comparing(SpecificationItem::getKey, Comparator.nullsLast(String::compareToIgnoreCase));
            case "title" -> Comparator.comparing(SpecificationItem::getTitle, Comparator.nullsLast(String::compareToIgnoreCase));
            case "type" -> Comparator.comparing(SpecificationItem::getType, Comparator.nullsLast(String::compareToIgnoreCase));
            case "state" -> Comparator.comparing(SpecificationItem::getState, Comparator.nullsLast(String::compareToIgnoreCase));
            case "phase" -> Comparator.comparing(SpecificationItem::getPhase, Comparator.nullsLast(String::compareToIgnoreCase));
            case "assignee" -> Comparator.comparing(SpecificationItem::getAssignee, Comparator.nullsLast(String::compareToIgnoreCase));
            case "storypoints" -> Comparator.comparing(SpecificationItem::getStoryPoints, Comparator.nullsLast(Double::compareTo));
            case "cycletime", "cycletimedays" -> Comparator.comparing(SpecificationItem::getCycleTimeDays, Comparator.nullsLast(Double::compareTo));
            case "leadtime", "leadtimedays" -> Comparator.comparing(SpecificationItem::getLeadTimeDays, Comparator.nullsLast(Double::compareTo));
            case "createdat" -> Comparator.comparing(SpecificationItem::getCreatedAt, Comparator.nullsLast(java.time.Instant::compareTo));
            case "updatedat" -> Comparator.comparing(SpecificationItem::getUpdatedAt, Comparator.nullsLast(java.time.Instant::compareTo));
            default -> Comparator.comparing(SpecificationItem::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
        };
    }

    /**
     * Converts an item to a row map for table widgets.
     */
    protected Map<String, Object> itemToRow(SpecificationItem item) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", item.getId());
        row.put("key", item.getKey());
        row.put("title", item.getTitle());
        row.put("type", item.getType());
        row.put("state", item.getState());
        row.put("phase", item.getPhase());
        row.put("assignee", item.getAssignee());
        row.put("storyPoints", item.getStoryPoints());
        row.put("cycleTimeDays", item.getCycleTimeDays());
        row.put("leadTimeDays", item.getLeadTimeDays());
        row.put("isDefect", item.isDefect());
        row.put("priority", item.getPriority());
        row.put("webUrl", item.getWebUrl());
        row.put("createdAt", item.getCreatedAt());
        row.put("updatedAt", item.getUpdatedAt());
        row.put("resolvedAt", item.getResolvedAt());
        row.put("regressionCount", item.getRegressionCount());
        return row;
    }
}
