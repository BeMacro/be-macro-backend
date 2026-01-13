package com.bemacro.platform.sync.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.platform.sync.domain.entity.SyncJob;
import com.bemacro.platform.sync.service.SyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/datasources/{datasourceId}/sync")
@RequiredArgsConstructor
@Slf4j
public class SyncController {

    private final SyncService syncService;

    @PostMapping
    public ApiResponse<String> triggerSync(@PathVariable UUID datasourceId) {
        log.info("Triggering sync for datasource: {}", datasourceId);
        syncService.convertAndSync(datasourceId);
        return ApiResponse.success("Sync started");
    }
}
