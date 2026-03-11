package com.bemacro.widget.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a Scorecard (KPI) widget.
 * Wraps a ComparisonValue to show a key metric with context.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScorecardWidgetData implements WidgetData {

    // The core metric data (Value + Comparison)
    private ComparisonValue value;

    private String suffix;             // e.g., "%", "ms"
    private String description;        // Tooltip text
}
