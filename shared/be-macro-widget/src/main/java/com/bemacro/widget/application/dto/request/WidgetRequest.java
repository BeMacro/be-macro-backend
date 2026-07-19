package com.bemacro.widget.application.dto.request;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Base class for all widget data requests.
 * Uses Jackson polymorphism if we ever need to mix types in a list,
 * but primarily designed to be extended by specific widgets.
 */
@Data
@SuperBuilder
@NoArgsConstructor
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "widgetType", visible = true)
public abstract class WidgetRequest {

    @NotNull(message = "analysisId is required")
    private UUID analysisId;

    private DateRange dateRange;

    private Map<String, Object> filters;

    private PageCriteria page;

    private SortCriteria sort;
    private SearchCriteria search;

    /**
     * Sub-context for detail/drill-down views.
     * When set, the widget may return a different response type (e.g. TableWidgetData)
     * showing individual item details instead of the aggregated chart/scorecard.
     * This is a general-purpose field usable by any module (git, specification, dora, etc.).
     */
    private String subContext;

    public Map<String, Object> getFilters() {
        if (Objects.isNull(filters)) {
            filters = new HashMap<>();
        }
        return filters;
    }

    public PageCriteria getPage() {
        if (Objects.isNull(page)) {
            page = PageCriteria.builder().build();
        }
        return page;
    }

    /**
     * @return The unique widget type identifier this request belongs to.
     */
    public abstract String getWidgetType();
}
