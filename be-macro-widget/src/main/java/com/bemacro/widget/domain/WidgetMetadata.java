package com.bemacro.widget.domain;

import com.bemacro.widget.design.WidgetStyleConfig;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Metadata describing a widget's capabilities.
 * Used by the Frontend to dynamically render filters and know what is available.
 */
@Data
@Builder
public class WidgetMetadata {

    private String type;            // e.g., "GIT.COMMIT_TRENDS"
    private String title;           // e.g., "Commit Activity"
    private String description;     // e.g., "Shows commit volume over time"

    // UI Capabilities
    private List<String> supportedFilters; // e.g., ["author", "branch"]
    private boolean supportsSearch;
    private boolean supportsPagination;
    private boolean supportsSorting;

    // Visualization Hint
    private String visualizationType; // e.g., "CHART", "TABLE", "METRIC"

    // Complete style configuration (colors, layout, filters, chart config)
    private WidgetStyleConfig styleConfig;
}
