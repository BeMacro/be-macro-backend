package com.bemacro.widget.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChartWidgetData implements WidgetData {
    // Standard G2Plot/AntD Charts format: Array of objects
    private List<Map<String, Object>> data;

    // Optional configuration hints
    private String xField;
    private String yField;
    private String seriesField;
}
