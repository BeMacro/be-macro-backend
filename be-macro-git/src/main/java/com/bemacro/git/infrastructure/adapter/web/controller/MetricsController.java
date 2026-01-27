package com.bemacro.git.infrastructure.adapter.web.controller;

import com.bemacro.git.application.service.bottleneck.BottleneckDetectionService;
import com.bemacro.git.application.service.bottleneck.dto.BottleneckResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

/**
 * REST controller for development analysis metrics.
 * Provides endpoints for bottleneck detection.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/development-analyses/{analysisId}/metrics")
@RequiredArgsConstructor
public class MetricsController {

        private final BottleneckDetectionService bottleneckDetectionService;

        /**
         * Get bottleneck detection results for an analysis.
         */
        @GetMapping("/bottlenecks")
        public ResponseEntity<BottleneckResponse> getBottlenecks(
                        @PathVariable UUID analysisId,
                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
                log.info("GET /metrics/bottlenecks for analysis: {}, range: {} to {}",
                                analysisId, startDate, endDate);

                BottleneckResponse response = bottleneckDetectionService.detectBottlenecks(
                                analysisId, startDate, endDate);

                return ResponseEntity.ok(response);
        }
}
