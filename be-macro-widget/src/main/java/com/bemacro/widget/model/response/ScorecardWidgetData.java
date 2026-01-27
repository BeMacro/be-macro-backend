package com.bemacro.widget.model.response;

import com.bemacro.widget.domain.TrendDirection;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a Scorecard (KPI) widget.
 * Shows a single key metric with a comparison to a previous period.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScorecardWidgetData implements WidgetData {

    private Object currentValue;       // The main number/text
    private Object previousValue;      // The comparison number

    private Double changePercentage;   // The calculated % diff
    private TrendDirection trendDirection; // INCREASED, DECREASED, STABLE

    private String suffix;             // e.g., "%", "ms"
    private String description;        // Tooltip text
}
