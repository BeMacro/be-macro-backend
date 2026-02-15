package com.bemacro.specification.presentation.controller;

import com.bemacro.specification.application.service.SpecificationMetricsService;
import com.bemacro.specification.application.service.bottleneck.SpecificationBottleneckDetectionService;
import com.bemacro.specification.application.service.bottleneck.SpecificationBottleneckDetectionService.SpecificationBottleneckResponse;
import com.bemacro.specification.model.dto.SpecificationMetricsDto;
import com.bemacro.widget.model.response.WidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/specification-analyses/{analysisId}/metrics")
@RequiredArgsConstructor
public class SpecificationMetricsController {

    private final SpecificationMetricsService metricsService;
    private final SpecificationBottleneckDetectionService bottleneckDetectionService;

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
        return ResponseEntity.ok(metricsService.getWidgetData(analysisId, widgetType));
    }

    /**
     * Get bottleneck detection results for the analysis.
     * Detects zombie items, stale items, ping-pong items, long cycle time, and more.
     */
    @GetMapping("/bottlenecks")
    public ResponseEntity<SpecificationBottleneckResponse> getBottlenecks(
            @PathVariable UUID analysisId) {
        return ResponseEntity.ok(bottleneckDetectionService.detectBottlenecks(analysisId));
    }
}
