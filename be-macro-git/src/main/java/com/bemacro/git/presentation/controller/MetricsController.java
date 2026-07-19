package com.bemacro.git.presentation.controller;

import com.bemacro.git.application.service.MetricsQueryService;
import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Metrics API: widget verisi servisten döner; controller sadece delegasyon yapar.
 * Supports optional pagination (page.page, page.size), sort (sort.field, sort.direction), and filters.
 */
@RestController
@RequestMapping("/api/v1/development-analyses/{analysisId}/metrics")
@RequiredArgsConstructor
public class MetricsController {

    private final MetricsQueryService metricsQueryService;

    @GetMapping("/{widgetType:.+}")
    @RequirePermission("git.view")
    public ResponseEntity<WidgetData> getMetrics(
            @PathVariable UUID analysisId,
            @PathVariable String widgetType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(value = "page.page", required = false) Integer pagePage,
            @RequestParam(value = "page.size", required = false) Integer pageSize,
            @RequestParam(value = "sort.field", required = false) String sortField,
            @RequestParam(value = "sort.direction", required = false) String sortDirection,
            @RequestParam(required = false) String subContext,
            HttpServletRequest request) {
        return ResponseEntity.ok(
                metricsQueryService.getWidgetData(analysisId, widgetType, startDate, endDate,
                        pagePage, pageSize, sortField, sortDirection,
                        extractFilters(request), subContext));
    }

    private Map<String, Object> extractFilters(HttpServletRequest request) {
        Map<String, Object> filters = new HashMap<>();
        for (Map.Entry<String, String[]> e : request.getParameterMap().entrySet()) {
            String key = e.getKey();
            if (key.startsWith("filters[") && key.endsWith("]") && e.getValue() != null && e.getValue().length > 0) {
                filters.put(key.substring(8, key.length() - 1), e.getValue()[0]);
            }
        }
        return filters;
    }
}
