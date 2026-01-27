package com.bemacro.widget.model.request;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.HashMap;
import java.util.Map;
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

    private UUID analysisId;
    private DateRange dateRange;

    // Generic filters for simple widgets
    @lombok.Builder.Default
    private Map<String, Object> filters = new HashMap<>();

    @lombok.Builder.Default
    private PageCriteria page = PageCriteria.builder().build();

    private SortCriteria sort;
    private SearchCriteria search;

    /**
     * @return The unique widget type identifier this request belongs to.
     */
    public abstract String getWidgetType();
}
