package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.service.BottleneckWidgetHelperService;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.WidgetRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for bottleneck widgets.
 * Single generic endpoint that dispatches to the appropriate widget provider.
 *
 * Widget Types:
 * - BOTTLENECK_HEALTH_SCORE: Overall health percentage
 * - BOTTLENECK_SEVERITY_SUMMARY: CRITICAL/WARNING/INFO counts with trend sparkline
 * - BOTTLENECK_LIST: All detected bottlenecks
 * - BOTTLENECK_DETAIL: Single bottleneck with formula (requires typeCode)
 * - BOTTLENECK_AFFECTED_ITEMS: Affected PRs/commits (requires typeCode)
 */
@RestController
@RequestMapping("/api/v1/bottleneck/widgets")
@RequiredArgsConstructor
public class BottleneckWidgetController {

    private final WidgetRegistry widgetRegistry;
    private final BottleneckWidgetHelperService bottleneckWidgetHelperService;

    /**
     * Get widget data for a specific widget type.
     *
     * @param widgetType Widget type (e.g., BOTTLENECK_HEALTH_SCORE, BOTTLENECK_LIST)
     * @param analysisId Analysis ID (development analysis or specification analysis)
     * @param startDate Optional start date (defaults to last 30 days)
     * @param endDate Optional end date (defaults to today)
     * @param typeCode Required for DETAIL and AFFECTED_ITEMS widgets
     * @param severity Required for SEVERITY_SUMMARY widget (CRITICAL, WARNING, INFO)
     * @param contextType Optional - auto-detected if only one module is active
     */
    @GetMapping("/{widgetType}")
    @RequirePermission("bottleneck.view")
    public ResponseEntity<WidgetData> getWidget(
            @PathVariable String widgetType,
            @RequestParam UUID analysisId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String typeCode,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String contextType) {

        // Parse widget type
        BottleneckWidgetType type = bottleneckWidgetHelperService.parseWidgetType(widgetType);

        // Auto-detect context type if not provided
        String resolvedContextType = contextType != null ? contextType : bottleneckWidgetHelperService.autoDetectContextType();

        Map<String, Object> filters = new HashMap<>();
        if (typeCode != null) {
            filters.put("ruleCode", typeCode);
        }
        if (severity != null) {
            filters.put("severity", severity);
        }

        BottleneckWidgetRequest request = BottleneckWidgetRequest.builder()
                .bottleneckWidgetType(type)
                .analysisId(analysisId)
                .contextType(resolvedContextType)
                .dateRange(bottleneckWidgetHelperService.buildDateRange(startDate, endDate))
                .filters(filters)
                .build();

        WidgetData data = widgetRegistry.getData(request);
        return ResponseEntity.ok(data);
    }

    /**
     * Get metadata for all available bottleneck widgets.
     */
    @GetMapping
    @RequirePermission("bottleneck.view")
    public ApiResponse<List<WidgetMetadata>> getWidgetMetadata() {
        List<WidgetMetadata> metadata = widgetRegistry.getAvailableWidgets("BOTTLENECK");
        return ApiResponse.success(metadata);
    }

}
