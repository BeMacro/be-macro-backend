package com.bemacro.git.infrastructure.adapter.web.controller;

import com.bemacro.git.application.service.bottleneck.BottleneckDetectionService;
import com.bemacro.git.application.service.bottleneck.dto.BottleneckResponse;
import com.bemacro.git.application.service.metrics.MetricOrchestrationService;
import com.bemacro.git.application.service.metrics.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

/**
 * REST controller for development analysis metrics.
 * Provides endpoints for overview metrics, drill-down queries, and bottleneck detection.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/development-analyses/{analysisId}/metrics")
@RequiredArgsConstructor
public class MetricsController {

    private final MetricOrchestrationService metricOrchestrationService;
    private final BottleneckDetectionService bottleneckDetectionService;

    /**
     * Get bottleneck detection results for an analysis.
     */
    @GetMapping("/bottlenecks")
    public ResponseEntity<BottleneckResponse> getBottlenecks(
            @PathVariable UUID analysisId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        log.info("GET /metrics/bottlenecks for analysis: {}, range: {} to {}",
                analysisId, startDate, endDate);

        BottleneckResponse response = bottleneckDetectionService.detectBottlenecks(
                analysisId, startDate, endDate);

        return ResponseEntity.ok(response);
    }

    /**
     * Get overview metrics for an analysis.
     */
    @GetMapping("/overview")
    public ResponseEntity<OverviewMetricsDto> getOverviewMetrics(
            @PathVariable UUID analysisId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        log.info("GET /metrics/overview for analysis: {}, range: {} to {}", 
                analysisId, startDate, endDate);
        
        OverviewMetricsDto metrics = metricOrchestrationService.getOverviewMetrics(
                analysisId, startDate, endDate);
        
        return ResponseEntity.ok(metrics);
    }

    /**
     * Get PR metrics drill-down.
     */
    @GetMapping("/prs")
    public ResponseEntity<PrDrillDownDto> getPrDrillDown(
            @PathVariable UUID analysisId,
            @RequestParam DrillDownRequest.MetricType metric,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "metric_value") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        log.info("GET /metrics/prs for analysis: {}, metric: {}", analysisId, metric);
        
        DrillDownRequest request = DrillDownRequest.builder()
                .metricType(metric)
                .startDate(startDate)
                .endDate(endDate)
                .page(page)
                .size(size)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();
        
        PrDrillDownDto result = metricOrchestrationService.getPrDrillDown(analysisId, request);
        
        return ResponseEntity.ok(result);
    }

    /**
     * Get commit metrics drill-down.
     */
    @GetMapping("/commits")
    public ResponseEntity<CommitDrillDownDto> getCommitDrillDown(
            @PathVariable UUID analysisId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String workTypeFilter,
            @RequestParam(required = false) String authorEmail,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "author_date") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        log.info("GET /metrics/commits for analysis: {}", analysisId);
        
        DrillDownRequest request = DrillDownRequest.builder()
                .metricType(DrillDownRequest.MetricType.COMMITS)
                .startDate(startDate)
                .endDate(endDate)
                .workTypeFilter(workTypeFilter)
                .authorEmail(authorEmail)
                .page(page)
                .size(size)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();
        
        CommitDrillDownDto result = metricOrchestrationService.getCommitDrillDown(analysisId, request);
        
        return ResponseEntity.ok(result);
    }

    /**
     * Get single PR details with full metrics.
     */
    @GetMapping("/prs/{prId}")
    public ResponseEntity<PrDetailDto> getPrDetail(
            @PathVariable UUID analysisId,
            @PathVariable UUID prId
    ) {
        log.info("GET /metrics/prs/{} for analysis: {}", prId, analysisId);
        
        // TODO: Implement PR detail endpoint
        return ResponseEntity.ok().build();
    }

    /**
     * Get single commit details with full metrics.
     */
    @GetMapping("/commits/{sha}")
    public ResponseEntity<CommitDetailDto> getCommitDetail(
            @PathVariable UUID analysisId,
            @PathVariable String sha
    ) {
        log.info("GET /metrics/commits/{} for analysis: {}", sha, analysisId);
        
        // TODO: Implement commit detail endpoint
        return ResponseEntity.ok().build();
    }

    /**
     * Get contributors summary.
     */
    @GetMapping("/contributors")
    public ResponseEntity<ContributorDrillDownDto> getContributors(
            @PathVariable UUID analysisId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "contribution_score") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir
    ) {
        log.info("GET /metrics/contributors for analysis: {}", analysisId);
        
        // TODO: Implement contributors endpoint
        return ResponseEntity.ok().build();
    }
}
