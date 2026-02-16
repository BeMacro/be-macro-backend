package com.bemacro.bottleneck.domain.valueobject;

import com.bemacro.widget.domain.WidgetType;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Widget types for bottleneck metrics display.
 * These widgets work across all modules (Development, Specification, etc.)
 * and use the BottleneckWidgetDataPort to fetch module-specific data.
 */
@Getter
@RequiredArgsConstructor
public enum BottleneckWidgetType implements WidgetType {

    BOTTLENECK_HEALTH_SCORE(
        "Health Score",
        "Overall health percentage based on OK bottleneck types"
    ),

    BOTTLENECK_SEVERITY_SUMMARY(
        "Severity Summary",
        "Summary of CRITICAL, WARNING, INFO counts with trend sparkline"
    ),

    BOTTLENECK_LIST(
        "Bottleneck List",
        "List of all detected bottlenecks with severity and details"
    ),

    BOTTLENECK_DETAIL(
        "Bottleneck Detail",
        "Single bottleneck details with formula display"
    ),

    BOTTLENECK_AFFECTED_ITEMS(
        "Affected Items",
        "List of PRs/commits affected by a specific bottleneck type"
    );

    private final String title;
    private final String description;

    private static final String NAMESPACE = "BOTTLENECK";

    @Override
    public String getNamespace() {
        return NAMESPACE;
    }

    @Override
    public String getName() {
        return this.name();
    }
}
