package com.bemacro.specification.presentation.controller;

import com.bemacro.specification.application.service.SpecificationAnalysisService;
import com.bemacro.specification.model.dto.SpecificationAnalysisRequest;
import com.bemacro.specification.model.dto.SpecificationAnalysisResponse;
import com.bemacro.specification.model.enums.AnalysisPlatform;
import com.bemacro.specification.model.enums.AnalysisStatus;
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
    public ResponseEntity<SpecificationAnalysisResponse> createAnalysis(
            @Valid @RequestBody SpecificationAnalysisRequest request) {
        SpecificationAnalysisResponse response = service.createAnalysis(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SpecificationAnalysisResponse> getAnalysis(@PathVariable UUID id) {
        SpecificationAnalysisResponse response = service.getAnalysis(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SpecificationAnalysisResponse> updateAnalysis(
            @PathVariable UUID id,
            @Valid @RequestBody SpecificationAnalysisRequest request) {
        SpecificationAnalysisResponse response = service.updateAnalysis(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAnalysis(@PathVariable UUID id) {
        service.deleteAnalysis(id);
        return ResponseEntity.noContent().build();
    }

    // ═══════════════════════════════════════════════════════════════
    // QUERY ENDPOINTS
    // ═══════════════════════════════════════════════════════════════

    @GetMapping
    public ResponseEntity<List<SpecificationAnalysisResponse>> getAllAnalyses() {
        List<SpecificationAnalysisResponse> responses = service.getAllAnalyses();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/datasource/{datasourceId}")
    public ResponseEntity<List<SpecificationAnalysisResponse>> getAnalysesByDatasource(
            @PathVariable UUID datasourceId) {
        List<SpecificationAnalysisResponse> responses = service.getAnalysesByDatasource(datasourceId);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<SpecificationAnalysisResponse>> getAnalysesByStatus(
            @PathVariable AnalysisStatus status) {
        List<SpecificationAnalysisResponse> responses = service.getAnalysesByStatus(status);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/platform/{platform}")
    public ResponseEntity<List<SpecificationAnalysisResponse>> getAnalysesByPlatform(
            @PathVariable AnalysisPlatform platform) {
        List<SpecificationAnalysisResponse> responses = service.getAnalysesByPlatform(platform);
        return ResponseEntity.ok(responses);
    }

    // ═══════════════════════════════════════════════════════════════
    // ACTION ENDPOINTS
    // ═══════════════════════════════════════════════════════════════

    @PostMapping("/{id}/reset")
    public ResponseEntity<SpecificationAnalysisResponse> resetAnalysis(@PathVariable UUID id) {
        SpecificationAnalysisResponse response = service.resetAnalysis(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/sync")
    public ResponseEntity<SpecificationAnalysisService.TriggerResult> triggerSync(@PathVariable UUID id) {
        SpecificationAnalysisService.TriggerResult response = service.triggerSync(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/reanalyze")
    public ResponseEntity<SpecificationAnalysisService.TriggerResult> triggerReanalysis(@PathVariable UUID id) {
        SpecificationAnalysisService.TriggerResult response = service.triggerReanalysis(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<SpecificationAnalysisResponse> pauseAnalysis(@PathVariable UUID id) {
        SpecificationAnalysisResponse response = service.pauseAnalysis(id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/resume")
    public ResponseEntity<SpecificationAnalysisResponse> resumeAnalysis(@PathVariable UUID id) {
        SpecificationAnalysisResponse response = service.resumeAnalysis(id);
        return ResponseEntity.ok(response);
    }
}
