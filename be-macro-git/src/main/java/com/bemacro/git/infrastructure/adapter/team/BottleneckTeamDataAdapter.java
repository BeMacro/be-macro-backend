package com.bemacro.git.infrastructure.adapter.team;

import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.organization.application.port.output.TeamBottleneckDataPort;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.WidgetRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class BottleneckTeamDataAdapter implements TeamBottleneckDataPort {

    private static final String CONTEXT_TYPE_DEVELOPMENT = "DEVELOPMENT";

    private final WidgetRegistry widgetRegistry;

    @Override
    public WidgetData getHealthScore(UUID analysisId, WidgetRequest request) {
        return executeBottleneckWidget(analysisId, BottleneckWidgetType.BOTTLENECK_HEALTH_SCORE, request);
    }

    @Override
    public WidgetData getSeveritySummary(UUID analysisId, String severity, WidgetRequest request) {
        BottleneckWidgetRequest bottleneckRequest = buildBottleneckRequest(
                analysisId, BottleneckWidgetType.BOTTLENECK_SEVERITY_SUMMARY, request);
        bottleneckRequest.getFilters().put("severity", severity);
        return widgetRegistry.getData(bottleneckRequest);
    }

    @Override
    public WidgetData getBottleneckList(UUID analysisId, WidgetRequest request) {
        return executeBottleneckWidget(analysisId, BottleneckWidgetType.BOTTLENECK_LIST, request);
    }

    private WidgetData executeBottleneckWidget(UUID analysisId, BottleneckWidgetType widgetType,
                                                WidgetRequest request) {
        BottleneckWidgetRequest bottleneckRequest = buildBottleneckRequest(analysisId, widgetType, request);
        return widgetRegistry.getData(bottleneckRequest);
    }

    private BottleneckWidgetRequest buildBottleneckRequest(UUID analysisId,
                                                            BottleneckWidgetType widgetType,
                                                            WidgetRequest baseRequest) {
        BottleneckWidgetRequest request = new BottleneckWidgetRequest();
        request.setAnalysisId(analysisId);
        request.setBottleneckWidgetType(widgetType);
        request.setContextType(CONTEXT_TYPE_DEVELOPMENT);
        request.setDateRange(baseRequest.getDateRange());
        request.setFilters(baseRequest.getFilters());
        request.setPage(baseRequest.getPage());
        request.setSort(baseRequest.getSort());
        return request;
    }
}
