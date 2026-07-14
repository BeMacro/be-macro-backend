package com.bemacro.organization.presentation.dto;

import java.util.List;

public record TeamMetricsResponse(
    Object aggregate,
    List<TeamMetricBreakdown> breakdown,
    String breakdownType,
    String aggregationMethod
) {}
