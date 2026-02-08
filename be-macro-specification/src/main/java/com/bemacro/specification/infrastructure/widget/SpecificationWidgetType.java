package com.bemacro.specification.infrastructure.widget;

import com.bemacro.widget.domain.WidgetType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Widget types for Specification Analysis metrics.
 * Namespace: SPECIFICATION.
 */
@Getter
@RequiredArgsConstructor
public enum SpecificationWidgetType implements WidgetType {

    PHASE_DISTRIBUTION("PHASE_DISTRIBUTION", "Work by Phase",
            "Distribution of work items across Backlog, In Progress, and Done"),
    ITEMS_BY_TYPE("ITEMS_BY_TYPE", "Items by Type",
            "Breakdown of work items by type (Story, Bug, Task, etc.)"),
    ITEMS_BY_STATE("ITEMS_BY_STATE", "Items by State",
            "Breakdown of work items by workflow state"),
    SPECIFICATION_SUMMARY("SPECIFICATION_SUMMARY", "Summary",
            "Total, Backlog, In Progress, Done, and Defect counts");

    private final String name;
    private final String title;
    private final String description;

    @Override
    public String getNamespace() {
        return "SPECIFICATION";
    }
}
