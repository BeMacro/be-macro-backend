package com.bemacro.dora.presentation.controller;

import com.bemacro.dora.application.service.DoraAnalysisService;
import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;
import com.bemacro.dora.presentation.dto.DoraEnvironmentConfigResponse;
import com.bemacro.dora.model.dto.DeploymentDto;
import com.bemacro.dora.model.dto.DoraMetricsSummaryDto;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dora/analyses/{analysisId}")
@RequiredArgsConstructor
public class DoraDataController {

    private final DoraAnalysisService analysisService;

    @GetMapping("/environments")
    @RequirePermission("dora.view")
    public ApiResponse<List<DoraEnvironmentConfigResponse>> getEnvironments(@PathVariable UUID analysisId) {
        List<DoraEnvironmentConfigResponse> dtos = analysisService.getEnvironmentConfigs(analysisId).stream()
                .map(config -> new DoraEnvironmentConfigResponse(
                        config.getId(),
                        config.getEnvironmentName(),
                        config.getEnvironmentType() != null ? config.getEnvironmentType().name() : null,
                        config.getIsProduction(),
                        config.getEnabled()))
                .toList();
        return ApiResponse.success(dtos);
    }

    @PutMapping("/environments")
    @RequirePermission("dora.manage")
    public ResponseEntity<Void> updateEnvironments(@PathVariable UUID analysisId, @Valid @RequestBody List<DoraEnvironmentConfig> configs) {
        analysisService.updateEnvironmentConfigs(analysisId, configs);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/deployments")
    @RequirePermission("dora.view")
    public ApiResponse<List<DeploymentDto>> getDeployments(@PathVariable UUID analysisId) {
        return ApiResponse.success(analysisService.getDeployments(analysisId));
    }

    @GetMapping("/metrics")
    @RequirePermission("dora.view")
    public ResponseEntity<ApiResponse<DoraMetricsSummaryDto>> getLatestMetrics(@PathVariable UUID analysisId) {
        return analysisService.getLatestMetrics(analysisId)
                .map(ApiResponse::success)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @GetMapping("/metrics/history")
    @RequirePermission("dora.view")
    public ApiResponse<List<DoraMetricsSummaryDto>> getMetricsHistory(
            @PathVariable UUID analysisId,
            @RequestParam(required = false) Instant startDate,
            @RequestParam(required = false) Instant endDate) {
        return ApiResponse.success(analysisService.getMetricsHistory(analysisId, startDate, endDate));
    }
}