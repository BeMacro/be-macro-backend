package com.bemacro.specification.infrastructure.widget;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.domain.WidgetType;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class SpecificationSummaryWidgetProvider extends AbstractSpecificationWidgetProvider<ScorecardWidgetData> {
    @Override public WidgetType getType() { return SpecificationWidgetType.SPEC_SUMMARY; }
    @Override public Class<SpecificationWidgetRequest> getRequestClass() { return SpecificationWidgetRequest.class; }
    @Override public ScorecardWidgetData getData(SpecificationWidgetRequest request) { return ScorecardWidgetData.builder().build(); }
}
