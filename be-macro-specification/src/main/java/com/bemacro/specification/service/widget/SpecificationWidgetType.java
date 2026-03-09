package com.bemacro.specification.service.widget;

import com.bemacro.widget.domain.WidgetType;
import lombok.Getter;
import lombok.AllArgsConstructor;

/**
 * Enumeration of all Specification-related widgets.
 */
@Getter
@AllArgsConstructor
public enum SpecificationWidgetType implements WidgetType {

    SPECIFICATION_METRICS("SPECIFICATION_METRICS", "Specification Metrics", "Provides metrics related to specification analysis.");

    private final String name;
    private final String title;
    private final String description;
    private final String visualizationType;

    @Override
    public String getNamespace() {
        return "SPECIFICATION";
    }
}
