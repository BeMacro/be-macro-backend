package com.bemacro.widgetexport.infrastructure.adapter;

import com.bemacro.widget.model.response.WidgetData;

public interface WidgetDataTableAdapter {

    boolean supports(WidgetData data);

    TableExportData toTableData(WidgetData data);
}
