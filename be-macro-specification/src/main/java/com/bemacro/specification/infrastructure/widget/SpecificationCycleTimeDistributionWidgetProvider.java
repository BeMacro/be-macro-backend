package com.bemacro.specification.infrastructure.widget;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.domain.WidgetType;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class SpecificationCycleTimeDistributionWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {
    @Override public WidgetType getType() { return SpecificationWidgetType.SPEC_SUMMARY; } // Placeholder
    @Override public Class<SpecificationWidgetRequest> getRequestClass() { return SpecificationWidgetRequest.class; }
    @Override public ChartWidgetData getData(SpecificationWidgetRequest r) { return ChartWidgetData.builder().build(); }
}
