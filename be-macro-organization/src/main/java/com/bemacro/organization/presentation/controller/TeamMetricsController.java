package com.bemacro.organization.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import com.bemacro.organization.application.service.TeamMetricsService;
import com.bemacro.organization.domain.enums.AggregationMethod;
import com.bemacro.organization.presentation.dto.TeamMetricsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/teams/{teamId}/metrics")
@RequiredArgsConstructor
public class TeamMetricsController {

    private final TeamMetricsService teamMetricsService;

    @GetMapping("/{widgetType:.+}")
    @RequirePermission("team.metric.read")
    public ApiResponse<TeamMetricsResponse> getTeamMetrics(
            @PathVariable UUID teamId,
            @PathVariable String widgetType,
            @RequestParam(defaultValue = "AVERAGE") AggregationMethod aggregation,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(
                teamMetricsService.getTeamMetrics(teamId, widgetType, aggregation, startDate, endDate));
    }

    @GetMapping("/{widgetType:.+}/detail")
    @RequirePermission("team.metric.read")
    public ApiResponse<TeamMetricsResponse> getTeamMetricsDetail(
            @PathVariable UUID teamId,
            @PathVariable String widgetType,
            @RequestParam UUID childId,
            @RequestParam(required = false, defaultValue = "ALL") String subContext,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(
                teamMetricsService.getTeamMetricsDetail(teamId, widgetType, childId, subContext, page, size));
    }
}
