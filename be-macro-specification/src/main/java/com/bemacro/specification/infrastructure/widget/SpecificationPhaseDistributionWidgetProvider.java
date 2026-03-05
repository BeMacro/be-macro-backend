package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.application.service.SpecificationMetricsService;
import com.bemacro.specification.model.dto.SpecificationMetricsDto;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SpecificationPhaseDistributionWidgetProvider
        extends BaseWidgetProvider<ChartWidgetData, SpecificationWidgetRequest> {

    private final SpecificationMetricsService metricsService;

    @Override
    public com.bemacro.widget.domain.WidgetType getType() {
        return SpecificationWidgetType.PHASE_DISTRIBUTION;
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

        List<Map<String, Object>> data = List.of(
                Map.<String, Object>of("name", "Backlog", "count", metrics.getBacklogCount()),
                Map.<String, Object>of("name", "In Progress", "count", metrics.getInProgressCount()),
                Map.<String, Object>of("name", "Done", "count", metrics.getDoneCount())
        );

        return ChartWidgetData.builder()
                .data(data)
                .xField("name")
                .yField("count")
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.PHASE_DISTRIBUTION.getFullType())
                .title(SpecificationWidgetType.PHASE_DISTRIBUTION.getTitle())
                .description(SpecificationWidgetType.PHASE_DISTRIBUTION.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
