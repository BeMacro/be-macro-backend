package com.bemacro.widget.domain.valueobject;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Widget size presets for responsive grid layouts.
 * Uses 12-column grid system.
 */
@Getter
@RequiredArgsConstructor
public enum WidgetSize {

    // Single metric cards
    SMALL_CARD(3, 1, 160, "Small scorecard - single metric"),

    // Standard cards
    MEDIUM_CARD(4, 1, 200, "Medium card - scorecard with trend"),

    // Charts
    HALF_WIDTH(6, 2, 320, "Half width - donut, gauge, small bar"),

    // Full width charts
    FULL_WIDTH(12, 2, 320, "Full width - line chart, stacked bar"),

    // Tables
    TABLE_COMPACT(6, 2, 280, "Compact table - 5 rows"),
    TABLE_STANDARD(12, 3, 400, "Standard table - 10 rows"),
    TABLE_EXPANDED(12, 4, 520, "Expanded table - 15+ rows"),

    // Network/Complex visualizations
    VISUALIZATION_LARGE(12, 4, 480, "Large visualization - network graph");

    private final int columns;      // Grid columns (1-12)
    private final int rows;         // Grid rows
    private final int minHeight;    // Minimum height in pixels
    private final String description;

    /**
     * Calculate aspect ratio.
     */
    public double getAspectRatio() {
        // Assuming each column is ~100px
        double width = columns * 100.0;
        return width / minHeight;
    }
}
