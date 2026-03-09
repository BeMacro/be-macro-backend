package com.bemacro.specification.service.widget;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.WidgetProvider;
public interface SpecificationWidgetProvider<T extends WidgetData> extends WidgetProvider<T, SpecificationWidgetRequest> {
}
