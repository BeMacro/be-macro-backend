package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.application.service.SpecificationMetricsService;
import com.bemacro.specification.model.dto.SpecificationMetricsDto;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SpecificationSummaryWidgetProvider
        extends BaseWidgetProvider<ScorecardWidgetData, SpecificationWidgetRequest> {

    private final SpecificationMetricsService metricsService;

    @Override
    public com.bemacro.widget.domain.WidgetType getType() {
        return SpecificationWidgetType.SPECIFICATION_SUMMARY;
    }

    @Override
    public Class<SpecificationWidgetRequest> getRequestClass() {
        return SpecificationWidgetRequest.class;
    }

    @Override
    public ScorecardWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);
        UUID analysisId = request.getAnalysisId();
        SpecificationMetricsDto metrics = metricsService.getMetrics(analysisId);

        ComparisonValue value = ComparisonValue.builder()
                .current(metrics.getTotalItems())
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(value)
                .description("Total work items (Backlog: " + metrics.getBacklogCount()
                        + ", In Progress: " + metrics.getInProgressCount()
                        + ", Done: " + metrics.getDoneCount()
                        + ", Defects: " + metrics.getDefectCount() + ")")
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.SPECIFICATION_SUMMARY.getFullType())
                .title(SpecificationWidgetType.SPECIFICATION_SUMMARY.getTitle())
                .description(SpecificationWidgetType.SPECIFICATION_SUMMARY.getDescription())
                .visualizationType("METRIC")
                .build();
    }
}
