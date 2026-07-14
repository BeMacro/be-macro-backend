package com.bemacro.widgetexport.application.port.output;

import com.bemacro.widget.application.dto.response.WidgetData;

public interface WidgetDataTableAdapterLookupPort {

    WidgetDataTableAdapter getAdapter(WidgetData data);
}
