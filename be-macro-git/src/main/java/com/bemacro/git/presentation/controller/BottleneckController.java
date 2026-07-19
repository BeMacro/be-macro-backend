package com.bemacro.git.presentation.controller;

import com.bemacro.git.application.service.bottleneck.BottleneckResultsService;
import com.bemacro.git.application.dto.BottleneckResponse;
import com.bemacro.common.model.ApiResponse;
import com.bemacro.identity.model.security.RequirePermission;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Bottleneck detection sonuçları API.
 * Tarih aralığı development analysis ayarlarından (sync/reanalysis ile aynı) alınır; parametre alınmaz.
 */
@RestController
@RequestMapping("/api/v1/development-analyses/{analysisId}/metrics")
@RequiredArgsConstructor
public class BottleneckController {

    private final BottleneckResultsService bottleneckResultsService;

    /** Sonuçları döndürür (storage + gerekirse otomatik tetikleme serviste). Tarih aralığı analizden. */
    @GetMapping("/bottlenecks")
    @RequirePermission("bottleneck.view")
    public ApiResponse<BottleneckResponse> getBottlenecks(@PathVariable UUID analysisId) {
        return ApiResponse.success(bottleneckResultsService.getBottlenecks(analysisId));
    }

    /** Manuel tetikleme: analiz ayarlarındaki tarih aralığı için detection çalıştırır. */
    @PostMapping("/bottlenecks/run")
    @RequirePermission("bottleneck.manage")
    public ResponseEntity<Void> runDetection(@PathVariable UUID analysisId) {
        bottleneckResultsService.runDetection(analysisId);
        return ResponseEntity.noContent().build();
    }
}
