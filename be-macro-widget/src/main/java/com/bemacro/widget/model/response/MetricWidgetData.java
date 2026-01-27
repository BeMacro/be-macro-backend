package com.bemacro.widget.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MetricWidgetData implements WidgetData {

    private Object value;       // The main number/text
    private Double trend;       // Percentage change (e.g., +15.2)
    private String status;      // e.g., "UP", "DOWN", "STABLE" or color code
    private String suffix;      // e.g., "%", "ms"
    private String description; // Tooltip text
}
