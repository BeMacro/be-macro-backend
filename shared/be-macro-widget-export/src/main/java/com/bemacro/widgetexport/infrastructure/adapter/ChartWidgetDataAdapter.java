package com.bemacro.widgetexport.infrastructure.adapter;

import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widgetexport.application.model.ColumnInfo;
import com.bemacro.widgetexport.application.model.TableExportData;
import com.bemacro.widgetexport.application.port.output.WidgetDataTableAdapter;
import org.springframework.stereotype.Component;

import java.util.*;

import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import java.util.Objects;

@Component
public class ChartWidgetDataAdapter implements WidgetDataTableAdapter {

    @Override
    public boolean supports(WidgetData data) {
        return data instanceof ChartWidgetData;
    }

    @Override
    public TableExportData toTableData(WidgetData data) {
        ChartWidgetData chartData = (ChartWidgetData) data;

        List<Map<String, Object>> rows = chartData.getData();
        if (CollectionUtils.isEmpty(rows)) {
            return new TableExportData(List.of(), List.of());
        }

        List<ColumnInfo> columns = buildColumnsFromChart(chartData, rows);

        return new TableExportData(columns, rows);
    }

    private List<ColumnInfo> buildColumnsFromChart(ChartWidgetData chartData, List<Map<String, Object>> rows) {
        // Collect ordered column keys: xField first, yField second, seriesField third, then remaining
        LinkedHashSet<String> orderedKeys = new LinkedHashSet<>();

        if (Objects.nonNull(chartData.getXField())) {
            orderedKeys.add(chartData.getXField());
        }
        if (Objects.nonNull(chartData.getYField())) {
            orderedKeys.add(chartData.getYField());
        }
        if (Objects.nonNull(chartData.getSeriesField())) {
            orderedKeys.add(chartData.getSeriesField());
        }
        if (Objects.nonNull(chartData.getAngleField())) {
            orderedKeys.add(chartData.getAngleField());
        }
        if (Objects.nonNull(chartData.getColorField())) {
            orderedKeys.add(chartData.getColorField());
        }

        // Add remaining keys from data
        rows.stream()
                .flatMap(row -> row.keySet().stream())
                .forEach(orderedKeys::add);

        return orderedKeys.stream()
                .map(key -> ColumnInfo.builder()
                        .key(key)
                        .title(formatTitle(key))
                        .type(inferType(key, chartData))
                        .build())
                .toList();
    }

    private String formatTitle(String key) {
        if (StringUtils.isBlank(key)) return key;
        // camelCase or snake_case → Title Case
        String spaced = key.replaceAll("([a-z])([A-Z])", "$1 $2")
                .replace('_', ' ');
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    private String inferType(String key, ChartWidgetData chartData) {
        if (key.equals(chartData.getYField()) || key.equals(chartData.getAngleField())) {
            return "number";
        }
        return "text";
    }
}
