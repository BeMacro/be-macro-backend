package com.bemacro.widget.domain.valueobject;

/**
 * Visualization types for widgets.
 * Provides rendering hints to the frontend.
 */
public enum VisualizationType {

    // Metrics
    SCORECARD,
    SCORECARD_GROUP,

    // Charts
    CHART,
    BAR_CHART,
    BAR_CHART_HORIZONTAL,
    BAR_CHART_STACKED,

    LINE_CHART,
    AREA_CHART,

    DONUT_CHART,
    PIE_CHART,

    GAUGE,
    GAUGE_WITH_LIST,

    // Tables
    TABLE,
    LEADERBOARD,
    CARD_LIST,

    // Complex
    NETWORK_GRAPH,
    HEATMAP,
    TREEMAP,

    // Simple
    METRIC,
    LIST;

}
