package com.bemacro.specification.presentation.controller;

import com.bemacro.specification.application.service.SpecificationMetricsService;
import com.bemacro.specification.model.dto.SpecificationMetricsDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/specification-analyses/{analysisId}/metrics")
@RequiredArgsConstructor
public class SpecificationMetricsController {

    private final SpecificationMetricsService metricsService;

    @GetMapping
    public ResponseEntity<SpecificationMetricsDto> getMetrics(@PathVariable UUID analysisId) {
        SpecificationMetricsDto metrics = metricsService.getMetrics(analysisId);
        return ResponseEntity.ok(metrics);
    }
}
