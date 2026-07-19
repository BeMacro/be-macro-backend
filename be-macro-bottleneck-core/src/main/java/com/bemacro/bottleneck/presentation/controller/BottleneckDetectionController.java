package com.bemacro.bottleneck.presentation.controller;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.service.BottleneckDetectionOrchestrationService;
import com.bemacro.bottleneck.application.service.BottleneckResultPersistenceService;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Controller for run detection and get results (standard format).
 * Orchestration and persistence are delegated to ports; implementing module provides persistence (and optionally evaluation).
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/bottleneck/detection")
@RequiredArgsConstructor
public class BottleneckDetectionController {

    private final BottleneckDetectionOrchestrationService orchestrationService;
    private final BottleneckResultPersistenceService persistenceService;

    /**
     * Run detection for the given context and date range.
     * Uses evaluation port (module) then persistence port (module).
     */
    @PostMapping("/run")
    @RequirePermission("bottleneck.manage")
    public ResponseEntity<Void> runDetection(
            @RequestParam UUID contextId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant rangeStart,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant rangeEnd) {
        log.info("POST /bottleneck/detection/run contextId={} range={} to {}", contextId, rangeStart, rangeEnd);
        orchestrationService.runDetection(contextId, rangeStart, rangeEnd);
        return ResponseEntity.noContent().build();
    }

    /**
     * Get persisted results for the given context and date range (standard format).
     */
    @GetMapping("/results")
    @RequirePermission("bottleneck.view")
    public ApiResponse<List<BottleneckResultDto>> getResults(
            @RequestParam UUID contextId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant rangeStart,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant rangeEnd) {
        log.info("GET /bottleneck/detection/results contextId={} range={} to {}", contextId, rangeStart, rangeEnd);
        List<BottleneckResultDto> results = persistenceService.getResults(contextId, rangeStart, rangeEnd);
        return ApiResponse.success(results);
    }
}
