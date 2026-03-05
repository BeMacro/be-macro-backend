package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.exception.ValidationException;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.valueobject.BottleneckWidgetType;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.application.dto.request.DateRange;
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
    private final List<BottleneckWidgetDataPort> dataPorts;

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
    public ResponseEntity<WidgetData> getWidget(
            @PathVariable String widgetType,
            @RequestParam UUID analysisId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String typeCode,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String contextType) {

        // Parse widget type
        BottleneckWidgetType type = parseWidgetType(widgetType);

        // Auto-detect context type if not provided
        String resolvedContextType = contextType != null ? contextType : autoDetectContextType();

        // Build filters
        Map<String, Object> filters = new HashMap<>();
        if (typeCode != null) {
            filters.put("typeCode", typeCode);
        }
        if (severity != null) {
            filters.put("severity", severity);
        }

        // Build request
        BottleneckWidgetRequest request = BottleneckWidgetRequest.builder()
                .bottleneckWidgetType(type)
                .analysisId(analysisId)
                .contextType(resolvedContextType)
                .dateRange(buildDateRange(startDate, endDate))
                .filters(filters)
                .build();

        WidgetData data = widgetRegistry.getData(request);
        return ResponseEntity.ok(data);
    }

    /**
     * Get metadata for all available bottleneck widgets.
     */
    @GetMapping
    public ResponseEntity<List<WidgetMetadata>> getWidgetMetadata() {
        List<WidgetMetadata> metadata = widgetRegistry.getAvailableWidgets("BOTTLENECK");
        return ResponseEntity.ok(metadata);
    }

    private BottleneckWidgetType parseWidgetType(String widgetType) {
        // Support both full type (BOTTLENECK_HEALTH_SCORE) and short type (HEALTH_SCORE)
        String normalized = widgetType.toUpperCase();
        if (!normalized.startsWith("BOTTLENECK_")) {
            normalized = "BOTTLENECK_" + normalized;
        }

        try {
            return BottleneckWidgetType.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("widgetType",
                    "Unknown widget type: " + widgetType +
                    ". Available types: HEALTH_SCORE, SEVERITY_SUMMARY, LIST, DETAIL, AFFECTED_ITEMS",
                    widgetType);
        }
    }

    private String autoDetectContextType() {
        Assert.notEmpty(dataPorts, ErrorCode.INTERNAL_ERROR, "error.noBottleneckDataPorts");
        if (dataPorts.size() == 1) {
            return dataPorts.get(0).getContextType();
        }
        // Default to DEVELOPMENT if multiple ports available
        return "DEVELOPMENT";
    }

    private DateRange buildDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null && endDate == null) {
            return null; // Let the provider use defaults
        }

        LocalDate effectiveStart = startDate != null ? startDate : LocalDate.now().minusDays(30);
        LocalDate effectiveEnd = endDate != null ? endDate : LocalDate.now();

        return DateRange.builder()
                .startDate(effectiveStart)
                .endDate(effectiveEnd)
                .build();
    }
}
