package com.bemacro.widgetexport.infrastructure.adapter;

import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class TableWidgetDataAdapter implements WidgetDataTableAdapter {

    @Override
    public boolean supports(WidgetData data) {
        return data instanceof TableWidgetData;
    }

    @Override
    public TableExportData toTableData(WidgetData data) {
        TableWidgetData tableData = (TableWidgetData) data;

        List<ColumnInfo> columns = tableData.getColumns().stream()
                .map(col -> ColumnInfo.builder()
                        .key(col.getDataIndex() != null ? col.getDataIndex() : col.getKey())
                        .title(col.getTitle())
                        .type("text")
                        .build())
                .collect(Collectors.toList());

        return new TableExportData(columns, tableData.getRows());
    }
}
