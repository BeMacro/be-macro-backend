package com.bemacro.bottleneck.application.service.widget.provider;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.domain.valueobject.SortDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.domain.valueobject.VisualizationType;
import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.request.PageCriteria;
import com.bemacro.widget.application.dto.request.SearchAttribute;
import com.bemacro.widget.application.dto.request.SearchCriteria;
import com.bemacro.widget.application.dto.request.SortCriteria;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Widget provider for affected items list.
 * Shows PRs/commits affected by a specific bottleneck type.
 * Used for lazy loading - called when user expands a bottleneck.
 */
@Component
public class AffectedItemsWidgetProvider extends AbstractBottleneckWidgetProvider<TableWidgetData> {

    @Override
    public WidgetType getType() {
        return BottleneckWidgetType.BOTTLENECK_AFFECTED_ITEMS;
    }

    @Override
    public TableWidgetData getData(BottleneckWidgetRequest request) {
        validateRequest(request);

        String typeCode = getRequiredFilter(request, "typeCode");
        BottleneckWidgetDataPort port = getDataPort(request.getContextType());
        DateRange dateRange = getDateRange(request);

        List<AffectedItemDto> items = port.getAffectedItems(
            request.getAnalysisId(),
            typeCode,
            dateRange.getStartDate(),
            dateRange.getEndDate()
        );

        // Convert to rows - domain-agnostic transformation
        List<Map<String, Object>> allRows = items.stream()
            .map(this::toRow)
            .collect(Collectors.toList());

        // Apply search/filter
        Stream<Map<String, Object>> filteredStream = applySearch(allRows.stream(), request.getSearch());

        // Apply sorting
        Stream<Map<String, Object>> sortedStream = applySort(filteredStream, request.getSort());

        // Count total before pagination
        List<Map<String, Object>> filteredRows = sortedStream.collect(Collectors.toList());
        long total = filteredRows.size();

        // Apply pagination
        List<Map<String, Object>> paginatedRows = applyPagination(filteredRows, request.getPage());

        // Get columns from module - allows each module to define its own columns
        String subjectType = items.isEmpty() ? null : items.get(0).getSubjectType();
        List<TableWidgetData.ColumnDef> columns = port.getColumnsForAffectedItems(subjectType, typeCode);

        return TableWidgetData.builder()
            .rows(paginatedRows)
            .total(total)
            .columns(columns)
            .build();
    }

    private Stream<Map<String, Object>> applySearch(Stream<Map<String, Object>> stream, SearchCriteria search) {
        if (search == null || search.getAttributes() == null || search.getAttributes().isEmpty()) {
            return stream;
        }
        // Apply all search attributes (AND logic)
        Stream<Map<String, Object>> result = stream;
        for (SearchAttribute attr : search.getAttributes()) {
            if (attr.getAttributeName() != null && attr.getSearchKey() != null) {
                String searchKey = attr.getSearchKey().toLowerCase();
                String attributeName = attr.getAttributeName();
                result = result.filter(row -> {
                    Object value = row.get(attributeName);
                    if (value == null) return false;
                    return value.toString().toLowerCase().contains(searchKey);
                });
            }
        }
        return result;
    }

    private Stream<Map<String, Object>> applySort(Stream<Map<String, Object>> stream, SortCriteria sort) {
        if (sort == null || sort.getField() == null) {
            // Default sort by date descending
            return stream.sorted((a, b) -> {
                Object dateA = a.get("createdAt");
                Object dateB = b.get("createdAt");
                if (dateA == null && dateB == null) return 0;
                if (dateA == null) return 1;
                if (dateB == null) return -1;
                return dateB.toString().compareTo(dateA.toString());
            });
        }

        String field = sort.getField();
        boolean ascending = sort.getDirection() == SortDirection.ASC;

        Comparator<Map<String, Object>> comparator = (a, b) -> {
            Object valA = a.get(field);
            Object valB = b.get(field);
            if (valA == null && valB == null) return 0;
            if (valA == null) return ascending ? -1 : 1;
            if (valB == null) return ascending ? 1 : -1;
            return valA.toString().compareToIgnoreCase(valB.toString());
        };

        return stream.sorted(ascending ? comparator : comparator.reversed());
    }

    // Pagination is now inherited from BaseWidgetProvider.applyPagination(List<I>, PageCriteria)

    /**
     * Convert AffectedItemDto to a row map.
     * Domain-agnostic: copies all base fields and all metadata fields.
     * Modules control what metadata they provide.
     */
    private Map<String, Object> toRow(AffectedItemDto item) {
        Map<String, Object> row = new LinkedHashMap<>();

        // Base fields (always present)
        row.put("id", item.getId());
        row.put("name", item.getDisplayName());
        row.put("type", item.getSubjectType());
        row.put("url", item.getUrl());

        // Copy all metadata fields directly - modules control what's included
        if (item.getMetadata() != null) {
            row.putAll(item.getMetadata());
        }

        return row;
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
            .type(BottleneckWidgetType.BOTTLENECK_AFFECTED_ITEMS.getFullType())
            .title(BottleneckWidgetType.BOTTLENECK_AFFECTED_ITEMS.getTitle())
            .description(BottleneckWidgetType.BOTTLENECK_AFFECTED_ITEMS.getDescription())
            .visualizationType(VisualizationType.TABLE.getCode())
            .supportedFilters(List.of("typeCode"))
            .supportsPagination(true)
            .build();
    }
}
