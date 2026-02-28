package com.bemacro.dora.infrastructure.adapter.web;

import com.bemacro.dora.application.service.DoraAnalysisService;
import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.infrastructure.adapter.web.dto.CreateDoraAnalysisRequest;
import com.bemacro.dora.infrastructure.adapter.web.dto.DoraAnalysisResponse;
import com.bemacro.dora.infrastructure.adapter.web.dto.UpdateDoraAnalysisRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dora/analyses")
@RequiredArgsConstructor
public class DoraAnalysisController {

    private final DoraAnalysisService doraAnalysisService;

    @PostMapping
    public ResponseEntity<DoraAnalysisResponse> create(@Valid @RequestBody CreateDoraAnalysisRequest request) {
        DoraAnalysis analysis = doraAnalysisService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(analysis));
    }

    @GetMapping
    public ResponseEntity<List<DoraAnalysisResponse>> getAll() {
        List<DoraAnalysisResponse> responses = doraAnalysisService.getAll().stream()
                .map(this::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DoraAnalysisResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(toResponse(doraAnalysisService.getById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DoraAnalysisResponse> update(@PathVariable UUID id, @RequestBody UpdateDoraAnalysisRequest request) {
        DoraAnalysis analysis = doraAnalysisService.update(id, request);
        return ResponseEntity.ok(toResponse(analysis));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        doraAnalysisService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reset")
    public ResponseEntity<DoraAnalysisResponse> reset(@PathVariable UUID id) {
        DoraAnalysis analysis = doraAnalysisService.resetAnalysis(id);
        return ResponseEntity.ok(toResponse(analysis));
    }

    @PostMapping("/{id}/sync")
    public ResponseEntity<Void> triggerSync(@PathVariable UUID id) {
        doraAnalysisService.triggerSync(id);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{id}/recalculate")
    public ResponseEntity<Void> recalculate(@PathVariable UUID id) {
        doraAnalysisService.recalculateMetrics(id);
        return ResponseEntity.accepted().build();
    }

    @PutMapping("/{id}/pause")
    public ResponseEntity<Void> pause(@PathVariable UUID id) {
        doraAnalysisService.pause(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/resume")
    public ResponseEntity<Void> resume(@PathVariable UUID id) {
        doraAnalysisService.resume(id);
        return ResponseEntity.ok().build();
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
