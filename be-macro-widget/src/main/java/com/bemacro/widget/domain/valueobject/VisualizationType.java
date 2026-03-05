package com.bemacro.widget.domain.valueobject;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Visualization types for widgets.
 * Provides rendering hints to the frontend.
 */
@Getter
@RequiredArgsConstructor
public enum VisualizationType {

    // Metrics
    SCORECARD("SCORECARD", WidgetSize.MEDIUM_CARD, "Single metric with trend indicator"),
    SCORECARD_GROUP("SCORECARD_GROUP", WidgetSize.HALF_WIDTH, "Multiple related metrics"),

    // Charts
    BAR_CHART("BAR_CHART", WidgetSize.HALF_WIDTH, "Vertical bar chart"),
    BAR_CHART_HORIZONTAL("BAR_CHART_HORIZONTAL", WidgetSize.HALF_WIDTH, "Horizontal bar chart"),
    BAR_CHART_STACKED("BAR_CHART_STACKED", WidgetSize.FULL_WIDTH, "Stacked bar chart"),

    LINE_CHART("LINE_CHART", WidgetSize.FULL_WIDTH, "Time series line chart"),
    AREA_CHART("AREA_CHART", WidgetSize.FULL_WIDTH, "Area chart with fill"),

    DONUT_CHART("DONUT_CHART", WidgetSize.HALF_WIDTH, "Donut/ring chart"),
    PIE_CHART("PIE_CHART", WidgetSize.HALF_WIDTH, "Pie chart"),

    GAUGE("GAUGE", WidgetSize.HALF_WIDTH, "Gauge/speedometer for scores"),
    GAUGE_WITH_LIST("GAUGE_WITH_LIST", WidgetSize.FULL_WIDTH, "Gauge with detail list"),

    // Tables
    TABLE("TABLE", WidgetSize.TABLE_STANDARD, "Data table"),
    LEADERBOARD("LEADERBOARD", WidgetSize.HALF_WIDTH, "Ranked list with badges"),
    CARD_LIST("CARD_LIST", WidgetSize.FULL_WIDTH, "List of cards"),

    // Complex
    NETWORK_GRAPH("NETWORK_GRAPH", WidgetSize.VISUALIZATION_LARGE, "Node-edge network"),
    HEATMAP("HEATMAP", WidgetSize.FULL_WIDTH, "Heat map matrix"),
    TREEMAP("TREEMAP", WidgetSize.FULL_WIDTH, "Hierarchical treemap");

    private final String code;
    private final WidgetSize defaultSize;
    private final String description;

    /**
     * Whether this visualization supports drill-down.
     */
    public boolean supportsDrillDown() {
        return switch (this) {
            case DONUT_CHART, BAR_CHART, BAR_CHART_HORIZONTAL, LEADERBOARD, TABLE, NETWORK_GRAPH -> true;
            default -> false;
        };
    }

    /**
     * Whether this visualization supports animation.
     */
    public boolean supportsAnimation() {
        return switch (this) {
            case SCORECARD, SCORECARD_GROUP, GAUGE -> true;
            case LINE_CHART, AREA_CHART, BAR_CHART, BAR_CHART_STACKED -> true;
            case DONUT_CHART, PIE_CHART -> true;
            default -> false;
        };
    }
}
