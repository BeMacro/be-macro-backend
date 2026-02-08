package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.application.service.SpecificationMetricsService;
import com.bemacro.specification.model.dto.SpecificationMetricsDto;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.model.response.ChartWidgetData;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.BaseWidgetProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SpecificationItemsByTypeWidgetProvider
        extends BaseWidgetProvider<ChartWidgetData, SpecificationWidgetRequest> {

    private final SpecificationMetricsService metricsService;

    @Override
    public com.bemacro.widget.domain.WidgetType getType() {
        return SpecificationWidgetType.ITEMS_BY_TYPE;
    }

    @Override
    public Class<SpecificationWidgetRequest> getRequestClass() {
        return SpecificationWidgetRequest.class;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);
        UUID analysisId = request.getAnalysisId();
        SpecificationMetricsDto metrics = metricsService.getMetrics(analysisId);

        List<Map<String, Object>> data = new ArrayList<>();
        if (metrics.getItemsByType() != null) {
            metrics.getItemsByType().forEach((name, value) ->
                    data.add(Map.<String, Object>of("name", name, "value", value)));
        }

        return ChartWidgetData.builder()
                .data(data)
                .angleField("value")
                .colorField("name")
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.ITEMS_BY_TYPE.getFullType())
                .title(SpecificationWidgetType.ITEMS_BY_TYPE.getTitle())
                .description(SpecificationWidgetType.ITEMS_BY_TYPE.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
