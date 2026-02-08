package com.bemacro.git.presentation.controller;

import com.bemacro.git.application.service.bottleneck.BottleneckDetectionService;
import com.bemacro.git.application.service.bottleneck.dto.BottleneckResponse;
import com.bemacro.git.application.service.bottleneck.dto.BottleneckSummary;
import com.bemacro.git.presentation.request.GetMetricsRequest;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.WidgetRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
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
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @ModelAttribute GetMetricsRequest request) {
        try {
            // Explicit binding: query params may not bind to @ModelAttribute in some setups
            request.setAnalysisId(analysisId);
            request.setWidgetType(widgetType);
            if (startDate != null) {
                request.setStartDate(startDate);
            }
            if (endDate != null) {
                request.setEndDate(endDate);
            }
            // Varsayılan: tarih yoksa son 30 gün (widget'ın boş dönmemesi için, find-all ile uyumlu)
            if (request.getDateRange() == null) {
                LocalDate end = endDate != null ? endDate : LocalDate.now();
                LocalDate start = startDate != null ? startDate : end.minusDays(30);
                request.setStartDate(start);
                request.setEndDate(end);
                log.debug("Metrics date range not provided, using default: {} to {}", start, end);
            }
            log.info("GET metrics for analysis: {}, widget: {}, range: {} to {}", analysisId, widgetType,
                    request.getStartDate(), request.getEndDate());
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
            log.error("Error detecting bottlenecks for analysis {}: {}", analysisId, e.getMessage(), e);
            BottleneckResponse fallback = BottleneckResponse.builder()
                    .summary(BottleneckSummary.empty())
                    .prBottlenecks(List.of())
                    .commitBottlenecks(List.of())
                    .okStatuses(List.of())
                    .build();
            return ResponseEntity.ok(fallback);
        }
    }
}
