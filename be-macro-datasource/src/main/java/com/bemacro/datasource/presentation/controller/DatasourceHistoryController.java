package com.bemacro.datasource.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.common.model.PageResponse;
import com.bemacro.datasource.model.dto.request.HistoryFilterRequest;
import com.bemacro.datasource.model.dto.response.DatasourceStatsResponse;
import com.bemacro.datasource.model.dto.response.HistoryResponse;
import com.bemacro.datasource.model.dto.response.TimelineResponse;
import com.bemacro.datasource.application.service.DatasourceHistoryService;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Controller for datasource history/activity log operations
 */
@RestController
@RequestMapping("/api/v1/datasources/{datasourceId}/history")
@RequiredArgsConstructor
@Slf4j
public class DatasourceHistoryController {

    private final DatasourceHistoryService historyService;

    @GetMapping
    @RequirePermission("datasource.view")
    public ApiResponse<PageResponse<HistoryResponse>> getHistory(
            @PathVariable UUID datasourceId,
            @Valid @ModelAttribute HistoryFilterRequest filter) {
        PageResponse<HistoryResponse> response = historyService.getHistory(datasourceId, filter);
        return ApiResponse.success(response);
    }

    @GetMapping("/stats")
    @RequirePermission("datasource.view")
    public ApiResponse<DatasourceStatsResponse> getStats(@PathVariable UUID datasourceId) {
        DatasourceStatsResponse stats = historyService.getStats(datasourceId);
        return ApiResponse.success(stats);
    }

    @GetMapping("/timeline")
    @RequirePermission("datasource.view")
    public ApiResponse<List<TimelineResponse>> getTimeline(@PathVariable UUID datasourceId) {
        List<TimelineResponse> timeline = historyService.getTimeline(datasourceId);
        return ApiResponse.success(timeline);
    }
}
