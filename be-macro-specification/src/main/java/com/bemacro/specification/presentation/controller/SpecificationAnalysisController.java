package com.bemacro.specification.presentation.controller;

import com.bemacro.specification.application.service.SpecificationAnalysisService;
import com.bemacro.specification.model.dto.SpecificationAnalysisRequest;
import com.bemacro.specification.model.dto.SpecificationAnalysisResponse;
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
@RequestMapping("/api/v1/analyses")
@RequiredArgsConstructor
public class SpecificationAnalysisController {

    private final SpecificationAnalysisService service;

    @GetMapping
    public ResponseEntity<List<SpecificationAnalysisResponse>> getAllAnalyses() {
        List<SpecificationAnalysisResponse> responses = service.getAllAnalyses();
        return ResponseEntity.ok(responses);
    }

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

    @GetMapping("/datasource/{datasourceId}")
    public ResponseEntity<List<SpecificationAnalysisResponse>> getAnalysesByDatasource(
            @PathVariable UUID datasourceId) {
        List<SpecificationAnalysisResponse> responses = service.getAnalysesByDatasource(datasourceId);
        return ResponseEntity.ok(responses);
    }
}
