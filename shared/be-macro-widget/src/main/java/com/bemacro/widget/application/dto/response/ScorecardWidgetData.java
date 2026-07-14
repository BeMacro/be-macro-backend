package com.bemacro.widget.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Value;

/**
 * Represents a Scorecard (KPI) widget.
 * Wraps a ComparisonValue to show a key metric with context.
 */
@Value
@Builder
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class ScorecardWidgetData implements WidgetData {

    // The core metric data (Value + Comparison)
    private ComparisonValue value;

    private String suffix;             // e.g., "%", "ms"
    private String description;        // Tooltip text
}
