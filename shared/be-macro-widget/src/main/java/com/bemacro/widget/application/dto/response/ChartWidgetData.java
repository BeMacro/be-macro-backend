package com.bemacro.widget.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.Value;

import java.util.List;
import java.util.Map;

@Value
@Builder
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class ChartWidgetData implements WidgetData {
    // Standard G2Plot/AntD Charts format: Array of objects
    private List<Map<String, Object>> data;

    // Optional configuration hints
    private String xField;
    private String yField;
    private String seriesField;
    
    // Pie chart specific fields
    private String angleField;
    private String colorField;

    // Rich metadata for formatting axes/legends
    private Map<String, Object> meta;

    // Tooltip configuration (e.g. custom formatters)
    private Map<String, Object> tooltip;
}
