package com.bemacro.dora.presentation.controller;

import com.bemacro.dora.application.dto.CreateDoraAnalysisRequest;
import com.bemacro.dora.application.dto.UpdateDoraAnalysisRequest;
import com.bemacro.dora.application.service.DoraAnalysisService;
import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.presentation.dto.DoraAnalysisResponse;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dora/analyses")
@RequiredArgsConstructor
public class DoraAnalysisController {

    private final DoraAnalysisService doraAnalysisService;

    @PostMapping
    @RequirePermission("dora.manage")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DoraAnalysisResponse> create(@Valid @RequestBody CreateDoraAnalysisRequest request) {
        return ApiResponse.success(toResponse(doraAnalysisService.create(request)));
    }

    @GetMapping
    @RequirePermission("dora.view")
    public ApiResponse<List<DoraAnalysisResponse>> getAll() {
        List<DoraAnalysisResponse> responses = doraAnalysisService.getAll().stream()
                .map(this::toResponse)
                .toList();
        return ApiResponse.success(responses);
    }

    @GetMapping("/{id}")
    @RequirePermission("dora.view")
    public ApiResponse<DoraAnalysisResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(toResponse(doraAnalysisService.getById(id)));
    }

    @PutMapping("/{id}")
    @RequirePermission("dora.manage")
    public ApiResponse<DoraAnalysisResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateDoraAnalysisRequest request) {
        DoraAnalysis analysis = doraAnalysisService.update(id, request);
        return ApiResponse.success(toResponse(analysis));
    }

    @DeleteMapping("/{id}")
    @RequirePermission("dora.manage")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        doraAnalysisService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reset")
    @RequirePermission("dora.manage")
    public ApiResponse<DoraAnalysisResponse> reset(@PathVariable UUID id) {
        DoraAnalysis analysis = doraAnalysisService.resetAnalysis(id);
        return ApiResponse.success(toResponse(analysis));
    }

    @PostMapping("/{id}/sync")
    @RequirePermission("dora.manage")
    public ResponseEntity<Void> triggerSync(@PathVariable UUID id) {
        doraAnalysisService.triggerSync(id);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{id}/recalculate")
    @RequirePermission("dora.manage")
    public ResponseEntity<Void> recalculate(@PathVariable UUID id) {
        doraAnalysisService.recalculateMetrics(id);
        return ResponseEntity.accepted().build();
    }

    @PutMapping("/{id}/pause")
    @RequirePermission("dora.manage")
    public ResponseEntity<Void> pause(@PathVariable UUID id) {
        doraAnalysisService.pause(id);
        return ResponseEntity.accepted().build();
    }

    @PutMapping("/{id}/resume")
    @RequirePermission("dora.manage")
    public ResponseEntity<Void> resume(@PathVariable UUID id) {
        doraAnalysisService.resume(id);
        return ResponseEntity.accepted().build();
    }

    private DoraAnalysisResponse toResponse(DoraAnalysis analysis) {
        return DoraAnalysisResponse.builder()
                .id(analysis.getId())
                .cicdDatasourceId(analysis.getCicdDatasourceId())
                .name(analysis.getName())
                .description(analysis.getDescription())
                .cicdPlatform(analysis.getCicdPlatform())
                .projectIdentifier(analysis.getProjectIdentifier())
                .status(analysis.getStatus())
                .schedulerEnabled(analysis.getSchedulerEnabled())
                .fetchIntervalMinutes(analysis.getFetchIntervalMinutes())
                .lastSyncAt(analysis.getLastSyncAt())
                .lastError(analysis.getLastError())
                .totalDeployments(analysis.getTotalDeployments())
                .createdAt(analysis.getCreatedAt())
                .updatedAt(analysis.getUpdatedAt())
                .build();
    }
}