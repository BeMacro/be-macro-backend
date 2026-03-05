package com.bemacro.widget.domain.valueobject;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Filter types available for widgets.
 * Defines how filters should be rendered in UI.
 */
@Getter
@RequiredArgsConstructor
public enum FilterType {

    // Date/Time filters
    DATE_RANGE("DATE_RANGE", "date_range", "Date range picker"),
    TIME_PERIOD("TIME_PERIOD", "select", "Predefined time periods (7d, 30d, 90d)"),

    // Selection filters
    SINGLE_SELECT("SINGLE_SELECT", "select", "Single option dropdown"),
    MULTI_SELECT("MULTI_SELECT", "multi_select", "Multiple option selection"),
    CHECKBOX("CHECKBOX", "checkbox", "Boolean toggle"),

    // Entity filters
    AUTHOR("AUTHOR", "multi_select", "Filter by author/contributor"),
    REVIEWER("REVIEWER", "multi_select", "Filter by reviewer"),
    TEAM("TEAM", "multi_select", "Filter by team"),
    REPOSITORY("REPOSITORY", "multi_select", "Filter by repository"),
    BRANCH("BRANCH", "multi_select", "Filter by branch"),

    // Metric filters
    PR_SIZE("PR_SIZE", "multi_select", "Filter by PR size category"),
    PR_STATE("PR_STATE", "multi_select", "Filter by PR state"),
    REVIEW_STATE("REVIEW_STATE", "multi_select", "Filter by review state"),
    HEALTH_STATUS("HEALTH_STATUS", "multi_select", "Filter by health status"),

    // Threshold filters
    MIN_VALUE("MIN_VALUE", "number", "Minimum value threshold"),
    MAX_VALUE("MAX_VALUE", "number", "Maximum value threshold"),

    // Search
    TEXT_SEARCH("TEXT_SEARCH", "text", "Free text search"),

    // Aggregation
    GROUP_BY("GROUP_BY", "select", "Group data by dimension"),
    CALCULATION_METHOD("CALCULATION_METHOD", "select", "Average, median, p90");

    private final String code;
    private final String uiComponent;
    private final String description;
}
