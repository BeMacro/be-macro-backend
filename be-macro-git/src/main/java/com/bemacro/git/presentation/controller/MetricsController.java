package com.bemacro.git.presentation.controller;

import com.bemacro.git.application.service.MetricsQueryService;
import com.bemacro.widget.model.response.WidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Metrics API: widget verisi servisten döner; controller sadece delegasyon yapar.
 */
@RestController
@RequestMapping("/api/v1/development-analyses/{analysisId}/metrics")
@RequiredArgsConstructor
public class MetricsController {

    private final MetricsQueryService metricsQueryService;

    @GetMapping("/{widgetType:.+}")
    public ResponseEntity<WidgetData> getMetrics(
            @PathVariable UUID analysisId,
            @PathVariable String widgetType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(
                metricsQueryService.getWidgetData(analysisId, widgetType, startDate, endDate));
    }
}
