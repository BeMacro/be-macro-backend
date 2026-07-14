package com.bemacro.organization.application.service;

import com.bemacro.organization.domain.enums.AggregationMethod;
import com.bemacro.organization.presentation.dto.TeamMetricsResponse;

import java.time.LocalDate;
import java.util.UUID;

public interface TeamMetricsService {

    TeamMetricsResponse getTeamMetrics(UUID teamId, String widgetType,
                                       AggregationMethod aggregationMethod,
                                       LocalDate startDate, LocalDate endDate);

    TeamMetricsResponse getTeamMetricsDetail(UUID teamId, String widgetType,
                                            UUID childId, String subContext,
                                            int page, int size);
}