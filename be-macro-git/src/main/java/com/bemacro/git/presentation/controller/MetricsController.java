package com.bemacro.git.presentation.controller;

import com.bemacro.git.application.service.bottleneck.BottleneckDetectionService;
import com.bemacro.git.application.service.bottleneck.dto.BottleneckResponse;
import com.bemacro.git.presentation.request.GetMetricsRequest;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.WidgetRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Metrics API: request = GetMetricsRequest (extends WidgetRequest), response =
 * widget type -> WidgetData.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/development-analyses/{analysisId}/metrics")
@RequiredArgsConstructor
public class MetricsController {

    private final WidgetRegistry widgetRegistry;
    private final BottleneckDetectionService bottleneckDetectionService;

    @GetMapping("/{widgetType:.+}")
    public ResponseEntity<WidgetData> getMetrics(
            @PathVariable UUID analysisId,
            @PathVariable String widgetType,
            @ModelAttribute GetMetricsRequest request) {
        try {
            log.info("GET metrics for analysis: {}, widget: {}", analysisId, widgetType);
            request.setAnalysisId(analysisId);
            request.setWidgetType(widgetType);
            WidgetData widgetData = widgetRegistry.getData(request);
            return ResponseEntity.ok(widgetData);
        } catch (Exception e) {
            log.error("Error getting metrics for widget: {}", widgetType, e);
            throw e;
        }
    }

    @GetMapping("/bottlenecks")
    public ResponseEntity<BottleneckResponse> getBottlenecks(
            @PathVariable UUID analysisId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        try {
            log.info("GET /metrics/bottlenecks for analysis: {}, range: {} to {}", analysisId, startDate, endDate);
            BottleneckResponse response = bottleneckDetectionService.detectBottlenecks(
                    analysisId, startDate, endDate);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Error detecting bottlenecks for analysis: {}", analysisId, e);
            throw e;
        }
    }
}
