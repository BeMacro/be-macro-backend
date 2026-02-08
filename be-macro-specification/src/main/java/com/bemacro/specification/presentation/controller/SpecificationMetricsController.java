package com.bemacro.specification.presentation.controller;

import com.bemacro.specification.application.service.SpecificationMetricsService;
import com.bemacro.specification.model.dto.SpecificationMetricsDto;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.WidgetRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/specification-analyses/{analysisId}/metrics")
@RequiredArgsConstructor
public class SpecificationMetricsController {

    private final SpecificationMetricsService metricsService;
    private final WidgetRegistry widgetRegistry;

    @GetMapping
    public ResponseEntity<SpecificationMetricsDto> getMetrics(@PathVariable UUID analysisId) {
        SpecificationMetricsDto metrics = metricsService.getMetrics(analysisId);
        return ResponseEntity.ok(metrics);
    }

    /**
     * Get widget data by type (e.g. SPECIFICATION.PHASE_DISTRIBUTION, SPECIFICATION.ITEMS_BY_TYPE).
     */
    @GetMapping("/widgets/{widgetType:.+}")
    public ResponseEntity<WidgetData> getWidget(
            @PathVariable UUID analysisId,
            @PathVariable String widgetType) {
        SpecificationWidgetRequest request = new SpecificationWidgetRequest();
        request.setAnalysisId(analysisId);
        request.setWidgetType(widgetType);
        WidgetData data = widgetRegistry.getData(request);
        return ResponseEntity.ok(data);
    }
}
