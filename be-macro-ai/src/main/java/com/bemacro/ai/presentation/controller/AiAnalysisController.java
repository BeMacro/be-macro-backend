package com.bemacro.ai.presentation.controller;

import com.bemacro.ai.application.service.AiAnalysisService;
import com.bemacro.common.model.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@Slf4j
public class AiAnalysisController {

    private final AiAnalysisService analysisService;

    @PostMapping("/datasources/{datasourceId}/sync")
    public ResponseEntity<ApiResponse<String>> sync(@PathVariable UUID datasourceId) {
        log.info("Request to sync AI data for datasource: {}", datasourceId);
        analysisService.collectData(datasourceId);
        return ResponseEntity.ok(ApiResponse.success("Sync started/completed successfully"));
    }
}
