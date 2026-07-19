package com.bemacro.specification.presentation.controller;

import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.specification.application.service.SpecificationMetricsService;
import com.bemacro.specification.application.service.bottleneck.SpecificationBottleneckDetectionService;
import com.bemacro.specification.application.service.bottleneck.SpecificationBottleneckDetectionService.SpecificationBottleneckResponse;
import com.bemacro.specification.model.dto.SpecificationMetricsDto;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.widget.application.dto.response.WidgetData;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/specification-analyses/{analysisId}/metrics")
@RequiredArgsConstructor
public class SpecificationMetricsController {

    private final SpecificationMetricsService metricsService;
    private final SpecificationBottleneckDetectionService bottleneckDetectionService;

    @GetMapping
    @RequirePermission("specification.view")
    public ApiResponse<SpecificationMetricsDto> getMetrics(@PathVariable UUID analysisId) {
        SpecificationMetricsDto metrics = metricsService.getMetrics(analysisId);
        return ApiResponse.success(metrics);
    }

    /**
     * Get widget data by type (e.g. SPECIFICATION.PHASE_DISTRIBUTION, SPECIFICATION.ITEMS_BY_TYPE).
     * Supports date range, pagination, sorting, and filters.
     */
    @GetMapping("/widgets/{widgetType:.+}")
    @RequirePermission("specification.view")
    public ResponseEntity<WidgetData> getWidget(
            @PathVariable UUID analysisId,
            @PathVariable String widgetType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "page.page", required = false) Integer pagePage,
            @RequestParam(name = "page.size", required = false) Integer pageSize,
            @RequestParam(name = "sort.field", required = false) String sortField,
            @RequestParam(name = "sort.direction", required = false) String sortDirection,
            @RequestParam(required = false) String subContext,
            HttpServletRequest httpRequest) {

        // Extract filters from query parameters (filters[key]=value)
        Map<String, Object> filters = new HashMap<>();
        for (Map.Entry<String, String[]> e : httpRequest.getParameterMap().entrySet()) {
            String key = e.getKey();
            if (key.startsWith("filters[") && key.endsWith("]") && e.getValue().length > 0) {
                String filterKey = key.substring(8, key.length() - 1);
                filters.put(filterKey, e.getValue()[0]);
            }
        }

        return ResponseEntity.ok(
                metricsService.getWidgetData(analysisId, widgetType, startDate, endDate,
                        pagePage, pageSize, sortField, sortDirection, filters, subContext));
    }

    /**
     * Get bottleneck detection results for the analysis.
     * Detects zombie items, stale items, ping-pong items, long cycle time, and more.
     */
    @GetMapping("/bottlenecks")
    @RequirePermission("specification.view")
    public ApiResponse<SpecificationBottleneckResponse> getBottlenecks(
            @PathVariable UUID analysisId) {
        return ApiResponse.success(bottleneckDetectionService.detectBottlenecks(analysisId));
    }
}
