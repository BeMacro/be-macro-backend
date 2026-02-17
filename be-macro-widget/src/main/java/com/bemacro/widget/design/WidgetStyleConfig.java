package com.bemacro.widget.design;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Complete style configuration for a widget.
 * Returned from backend to ensure consistent styling across platforms.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WidgetStyleConfig {

    // Layout
    private LayoutConfig layout;

    // Colors
    private ColorConfig colors;

    // Filters
    private List<FilterConfig> filters;

    // Chart-specific
    private ChartConfig chart;

    // Table-specific
    private TableConfig table;

    // Interactions
    private InteractionConfig interactions;

    /**
     * Layout configuration.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LayoutConfig {
        private int columns;          // Grid columns (1-12)
        private int rows;             // Grid rows
        private int minHeight;        // Minimum height in px
        private int padding;          // Internal padding
        private String visualizationType;
    }

    /**
     * Color configuration for the widget.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ColorConfig {
        // Health status colors
        private Map<String, StatusColor> healthColors;

        // Series colors (for charts)
        private List<String> seriesColors;

        // Category colors (for specific data types)
        private Map<String, String> categoryColors;

        // Trend colors
        private TrendColorConfig trend;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class StatusColor {
            private String main;
            private String background;
            private String text;
        }

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class TrendColorConfig {
            private String positive;
            private String negative;
            private String neutral;
            private boolean lowerIsBetter;  // If true, decrease is green
        }
    }

    /**
     * Filter configuration.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FilterConfig {
        private String key;           // Filter key in request
        private String label;         // Display label
        private String type;          // Filter type (select, multi_select, etc.)
        private List<FilterOption> options;  // Available options
        private Object defaultValue;  // Default value
        private boolean required;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class FilterOption {
            private String value;
            private String label;
            private String color;     // Optional color for the option
        }
    }

    /**
     * Chart-specific configuration.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChartConfig {
        private String type;          // bar, line, donut, gauge, etc.
        private boolean stacked;
        private boolean showLegend;
        private String legendPosition; // top, bottom, left, right
        private boolean showGrid;
        private boolean showTooltip;
        private boolean animate;

        // Axis configuration
        private AxisConfig xAxis;
        private AxisConfig yAxis;

        // Benchmark lines
        private List<BenchmarkLine> benchmarks;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class AxisConfig {
            private String label;
            private String format;    // number, percentage, duration, date
            private Double min;
            private Double max;
        }

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class BenchmarkLine {
            private String label;
            private double value;
            private String color;
            private String dashPattern; // "solid", "dashed", "dotted"
        }
    }

    /**
     * Table-specific configuration.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TableConfig {
        private List<ColumnConfig> columns;
        private int pageSize;
        private boolean sortable;
        private boolean searchable;
        private boolean paginated;
        private String rowHoverColor;
        private String headerBgColor;

        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class ColumnConfig {
            private String key;
            private String label;
            private String type;      // text, number, percentage, duration, status, avatar
            private int width;        // Column width in px or %
            private boolean sortable;
            private String align;     // left, center, right
            private String format;    // Formatting pattern
        }
    }

    /**
     * Interaction configuration.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InteractionConfig {
        private boolean drillDownEnabled;
        private String drillDownTarget;   // Widget or page to navigate
        private boolean exportEnabled;
        private List<String> exportFormats; // csv, xlsx, pdf
        private boolean refreshEnabled;
        private int autoRefreshSeconds;   // 0 = disabled
    }
}
