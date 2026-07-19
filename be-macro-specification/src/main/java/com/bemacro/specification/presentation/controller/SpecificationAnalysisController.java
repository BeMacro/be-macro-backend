package com.bemacro.specification.presentation.controller;

import com.bemacro.specification.application.service.SpecificationAnalysisService;
import com.bemacro.specification.model.dto.SpecificationAnalysisRequest;
import com.bemacro.specification.model.dto.SpecificationAnalysisResponse;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for managing Specification Analysis configurations.
 */
@RestController
@RequestMapping("/api/v1/specification-analyses")
@RequiredArgsConstructor
public class SpecificationAnalysisController {

    private final SpecificationAnalysisService service;

    // ═══════════════════════════════════════════════════════════════
    // CRUD ENDPOINTS
    // ═══════════════════════════════════════════════════════════════

    @PostMapping
    @RequirePermission("specification.manage")
    public ResponseEntity<ApiResponse<SpecificationAnalysisResponse>> createAnalysis(
            @Valid @RequestBody SpecificationAnalysisRequest request) {
        SpecificationAnalysisResponse response = service.createAnalysis(request);
        return new ResponseEntity<>(ApiResponse.success(response), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @RequirePermission("specification.view")
    public ApiResponse<SpecificationAnalysisResponse> getAnalysis(@PathVariable UUID id) {
        SpecificationAnalysisResponse response = service.getAnalysis(id);
        return ApiResponse.success(response);
    }

    @PutMapping("/{id}")
    @RequirePermission("specification.manage")
    public ApiResponse<SpecificationAnalysisResponse> updateAnalysis(
            @PathVariable UUID id,
            @Valid @RequestBody SpecificationAnalysisRequest request) {
        SpecificationAnalysisResponse response = service.updateAnalysis(id, request);
        return ApiResponse.success(response);
    }

    @DeleteMapping("/{id}")
    @RequirePermission("specification.manage")
    public ResponseEntity<Void> deleteAnalysis(@PathVariable UUID id) {
        service.deleteAnalysis(id);
        return ResponseEntity.noContent().build();
    }

    // ═══════════════════════════════════════════════════════════════
    // QUERY ENDPOINTS
    // ═══════════════════════════════════════════════════════════════

    @GetMapping
    @RequirePermission("specification.view")
    public ApiResponse<List<SpecificationAnalysisResponse>> getAllAnalyses() {
        List<SpecificationAnalysisResponse> responses = service.getAllAnalyses();
        return ApiResponse.success(responses);
    }

    @GetMapping("/datasource/{datasourceId}")
    @RequirePermission("specification.view")
    public ApiResponse<List<SpecificationAnalysisResponse>> getAnalysesByDatasource(
            @PathVariable UUID datasourceId) {
        List<SpecificationAnalysisResponse> responses = service.getAnalysesByDatasource(datasourceId);
        return ApiResponse.success(responses);
    }

    @GetMapping("/status/{status}")
    @RequirePermission("specification.view")
    public ApiResponse<List<SpecificationAnalysisResponse>> getAnalysesByStatus(
            @PathVariable AnalysisStatus status) {
        List<SpecificationAnalysisResponse> responses = service.getAnalysesByStatus(status);
        return ApiResponse.success(responses);
    }

    @GetMapping("/platform/{platform}")
    @RequirePermission("specification.view")
    public ApiResponse<List<SpecificationAnalysisResponse>> getAnalysesByPlatform(
            @PathVariable AnalysisPlatform platform) {
        List<SpecificationAnalysisResponse> responses = service.getAnalysesByPlatform(platform);
        return ApiResponse.success(responses);
    }

    // ═══════════════════════════════════════════════════════════════
    // ACTION ENDPOINTS
    // ═══════════════════════════════════════════════════════════════

    @PostMapping("/{id}/reset")
    @RequirePermission("specification.manage")
    public ApiResponse<SpecificationAnalysisResponse> resetAnalysis(@PathVariable UUID id) {
        SpecificationAnalysisResponse response = service.resetAnalysis(id);
        return ApiResponse.success(response);
    }

    @PostMapping("/{id}/sync")
    @RequirePermission("specification.manage")
    public ApiResponse<SpecificationAnalysisService.TriggerResult> triggerSync(@PathVariable UUID id) {
        SpecificationAnalysisService.TriggerResult response = service.triggerSync(id);
        return ApiResponse.success(response);
    }

    @PostMapping("/{id}/reanalyze")
    @RequirePermission("specification.manage")
    public ApiResponse<SpecificationAnalysisService.TriggerResult> triggerReanalysis(@PathVariable UUID id) {
        SpecificationAnalysisService.TriggerResult response = service.triggerReanalysis(id);
        return ApiResponse.success(response);
    }

    @PostMapping("/{id}/pause")
    @RequirePermission("specification.manage")
    public ApiResponse<SpecificationAnalysisResponse> pauseAnalysis(@PathVariable UUID id) {
        SpecificationAnalysisResponse response = service.pauseAnalysis(id);
        return ApiResponse.success(response);
    }

    @PostMapping("/{id}/resume")
    @RequirePermission("specification.manage")
    public ApiResponse<SpecificationAnalysisResponse> resumeAnalysis(@PathVariable UUID id) {
        SpecificationAnalysisResponse response = service.resumeAnalysis(id);
        return ApiResponse.success(response);
    }
}
