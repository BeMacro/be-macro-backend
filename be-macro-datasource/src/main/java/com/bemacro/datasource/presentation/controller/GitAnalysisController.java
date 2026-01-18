package com.bemacro.datasource.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.common.port.GitAnalysisPort.GitAnalysisResult;
import com.bemacro.datasource.application.service.GitAnalysisService;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

/**
 * REST controller for git analysis operations.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/datasources/{datasourceId}/git")
@RequiredArgsConstructor
public class GitAnalysisController {

    private final GitAnalysisService gitAnalysisService;

    /**
     * Triggers commit collection for a datasource.
     *
     * POST /api/v1/datasources/{datasourceId}/git/analyze
     */
    @PostMapping("/analyze")
    public ResponseEntity<ApiResponse<GitAnalysisResult>> analyzeCommits(
            @PathVariable @NotNull UUID datasourceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate) {

        log.info("API: Triggering git analysis for datasource: {}", datasourceId);

        GitAnalysisResult result = gitAnalysisService.analyzeCommits(datasourceId, startDate, endDate);

        if ("SUCCESS".equals(result.status())) {
            return ResponseEntity.ok(ApiResponse.success(result));
        } else {
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error(result.errorMessage()));
        }
    }

    /**
     * Gets analysis status for a datasource.
     *
     * GET /api/v1/datasources/{datasourceId}/git/status
     */
    @GetMapping("/status")
    public ResponseEntity<ApiResponse<GitAnalysisStatusResponse>> getStatus(
            @PathVariable @NotNull UUID datasourceId) {

        // TODO: Implement status tracking
        return ResponseEntity.ok(ApiResponse.success(
                new GitAnalysisStatusResponse(datasourceId, "IDLE", null, null)));
    }

    record GitAnalysisStatusResponse(
            UUID datasourceId,
            String status,
            Instant lastAnalysisAt,
            Integer commitCount) {
    }
}
