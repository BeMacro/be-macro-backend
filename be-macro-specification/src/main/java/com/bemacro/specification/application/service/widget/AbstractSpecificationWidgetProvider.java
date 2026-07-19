package com.bemacro.specification.application.service.widget;

import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.application.port.output.SpecificationAnalysisRepository;
import com.bemacro.specification.application.port.output.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.valueobject.SortDirection;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import com.bemacro.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.function.Function;

import static com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;

@Slf4j
public abstract class AbstractSpecificationWidgetProvider<T extends WidgetData>
        extends BaseWidgetProvider<T, SpecificationWidgetRequest> {

    protected final SpecificationItemRepository itemRepository;
    protected final SpecificationAnalysisRepository analysisRepository;

    protected AbstractSpecificationWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository,
            StatisticsCalculator stats) {
        super(stats);
        this.itemRepository = itemRepository;
        this.analysisRepository = analysisRepository;
    }

    @Override
    public Class<SpecificationWidgetRequest> getRequestClass() {
        return SpecificationWidgetRequest.class;
    }

    protected List<SpecificationItem> fetchItems(SpecificationWidgetRequest request) {
        validateRequest(request);
        List<SpecificationItem> items = itemRepository.findByAnalysisId(request.getAnalysisId());
        log.debug("fetchItems analysis={} -> {} items", request.getAnalysisId(), items.size());
        return items;
    }

    protected List<SpecificationItem> fetchItemsWithFilters(SpecificationWidgetRequest request) {
        List<SpecificationItem> items = fetchItems(request);
        return applyFilters(items, request);
    }

    protected SpecificationAnalysis getAnalysis(UUID analysisId) {
        return analysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("SpecificationAnalysis", analysisId));
    }

    protected List<SpecificationItem> applyFilters(List<SpecificationItem> items, SpecificationWidgetRequest request) {
        if (CollectionUtils.isEmpty(items)) {
            return List.of();
        }
        if (MapUtils.isEmpty(request.getFilters())) {
            return items;
        }

        Map<String, Object> filters = request.getFilters();
        return items.stream()
                .filter(item -> matchesKeysFilter(item, filters))
                .filter(item -> matchesPhaseFilter(item, filters))
                .filter(item -> matchesTypeFilter(item, filters))
                .filter(item -> matchesStateFilter(item, filters))
                .filter(item -> matchesAssigneeFilter(item, filters))
                .filter(item -> matchesDefectFilter(item, filters))
                .filter(item -> matchesSearchQuery(item, filters))
                .toList();
    }

    protected List<SpecificationItem> applySorting(List<SpecificationItem> items, SpecificationWidgetRequest request) {
        return applySorting(items, request,
                Comparator.comparing(SpecificationItem::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())),
                this::getComparator);
    }

    protected List<SpecificationItem> applyItemPagination(List<SpecificationItem> items, SpecificationWidgetRequest request) {
        return applyPagination(items, request.getPage());
    }

    @SuppressWarnings("unchecked")
    private boolean matchesKeysFilter(SpecificationItem item, Map<String, Object> filters) {
        Object keys = filters.get("keys");
        if (Objects.isNull(keys)) return true;
        if (keys instanceof Collection<?> keyCollection) {
            return keyCollection.stream().anyMatch(k -> k.toString().equals(item.getKey()));
        }
        String keysStr = keys.toString();
        if (keysStr.isBlank()) return true;
        Set<String> keySet = Set.of(keysStr.split(","));
        return keySet.contains(item.getKey());
    }

    private boolean matchesPhaseFilter(SpecificationItem item, Map<String, Object> filters) {
        Object phase = filters.get("phase");
        if (Objects.isNull(phase)) return true;
        return phase.toString().equalsIgnoreCase(item.getPhase());
    }

    private boolean matchesTypeFilter(SpecificationItem item, Map<String, Object> filters) {
        Object type = filters.get("type");
        if (Objects.isNull(type)) return true;
        if (type instanceof Collection<?> types) {
            return types.stream().anyMatch(t -> t.toString().equalsIgnoreCase(item.getType()));
        }
        return type.toString().equalsIgnoreCase(item.getType());
    }

    private boolean matchesStateFilter(SpecificationItem item, Map<String, Object> filters) {
        Object state = filters.get("state");
        if (Objects.isNull(state)) return true;
        if (state instanceof Collection<?> states) {
            return states.stream().anyMatch(s -> s.toString().equalsIgnoreCase(item.getState()));
        }
        return state.toString().equalsIgnoreCase(item.getState());
    }

    private boolean matchesAssigneeFilter(SpecificationItem item, Map<String, Object> filters) {
        Object assignee = filters.get("assignee");
        if (Objects.isNull(assignee)) return true;
        if (Objects.isNull(item.getAssignee())) return false;
        return item.getAssignee().toLowerCase().contains(assignee.toString().toLowerCase());
    }

    private boolean matchesDefectFilter(SpecificationItem item, Map<String, Object> filters) {
        Object isDefect = filters.get("isDefect");
        if (Objects.isNull(isDefect)) return true;
        boolean defectFilter = Boolean.parseBoolean(isDefect.toString());
        return item.isDefect() == defectFilter;
    }

    private boolean matchesSearchQuery(SpecificationItem item, Map<String, Object> filters) {
        Object query = filters.get("searchQuery");
        if (Objects.isNull(query) || query.toString().isBlank()) {
            query = filters.get("detailSearch");
        }
        if (Objects.isNull(query) || query.toString().isBlank()) return true;
        String search = query.toString().toLowerCase();
        return (Objects.nonNull(item.getKey()) && item.getKey().toLowerCase().contains(search)) ||
                (Objects.nonNull(item.getTitle()) && item.getTitle().toLowerCase().contains(search));
    }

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

    protected TableWidgetData buildDetailTable(
            List<SpecificationItem> items,
            SpecificationWidgetRequest request,
            List<ColumnDef> columns,
            Function<SpecificationItem, Map<String, Object>> rowMapper) {
        return buildDetailTable(items, request, columns,
                Comparator.comparing(SpecificationItem::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())),
                this::getComparator,
                rowMapper);
    }
}
