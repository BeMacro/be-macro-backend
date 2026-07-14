package com.bemacro.widgetexport.application.port.output;

import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widgetexport.application.model.TableExportData;

public interface WidgetDataTableAdapter {

    boolean supports(WidgetData data);

    TableExportData toTableData(WidgetData data);
}
