package com.bemacro.specification.infrastructure.widget;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.domain.WidgetType;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class SpecificationItemsByTypeWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {
    @Override public WidgetType getType() { return SpecificationWidgetType.SPEC_ITEMS_BY_TYPE; }
    @Override public Class<SpecificationWidgetRequest> getRequestClass() { return SpecificationWidgetRequest.class; }
    @Override public ChartWidgetData getData(SpecificationWidgetRequest request) { return ChartWidgetData.builder().build(); }
}
