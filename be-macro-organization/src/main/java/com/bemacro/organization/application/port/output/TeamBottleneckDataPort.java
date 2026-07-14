package com.bemacro.organization.application.port.output;

import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.WidgetData;

import java.util.UUID;

/**
 * Port for fetching bottleneck widget data from the bottleneck/git modules.
 * Each method corresponds to a specific bottleneck widget type,
 * allowing the organization module to aggregate per-analysis bottleneck data.
 */
public interface TeamBottleneckDataPort {

    WidgetData getHealthScore(UUID analysisId, WidgetRequest request);

    WidgetData getSeveritySummary(UUID analysisId, String severity, WidgetRequest request);

    WidgetData getBottleneckList(UUID analysisId, WidgetRequest request);
}
