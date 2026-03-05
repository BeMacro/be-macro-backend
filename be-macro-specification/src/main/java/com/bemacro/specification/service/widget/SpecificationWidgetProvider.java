package com.bemacro.specification.service.widget;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.specification.service.widget.model.request.SpecificationWidgetRequest;
import com.bemacro.widget.application.service.WidgetProvider;
import org.springframework.stereotype.Component;

import java.util.Collections;

@Component
public class SpecificationWidgetProvider implements WidgetProvider<ScorecardWidgetData, SpecificationWidgetRequest> {

    private static final SpecificationWidgetType WIDGET_TYPE = SpecificationWidgetType.SPECIFICATION_METRICS;

    @Override
    public SpecificationWidgetType getType() {
        return WIDGET_TYPE;
    }

    @Override
    public Class<SpecificationWidgetRequest> getRequestClass() {
        return SpecificationWidgetRequest.class;
    }

    @Override
    public ScorecardWidgetData getData(SpecificationWidgetRequest request) {
        // In the future, this will perform real analysis.
        // For now, return dummy data.
        ComparisonValue value = ComparisonValue.builder()
                .current(100)
                .previous(80)
                .changePercentage(25.0)
                .direction(TrendDirection.INCREASED)
                .build();

        return ScorecardWidgetData.builder()
                .value(value)
                .description("This is a sample specification metric.")
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(WIDGET_TYPE.getFullType())
                .title(WIDGET_TYPE.getTitle())
                .description(WIDGET_TYPE.getDescription())
                .visualizationType("SCORECARD")
                .supportedFilters(Collections.emptyList())
                .supportsSearch(false)
                .supportsPagination(false)
                .supportsSorting(false)
                .build();
    }
}
