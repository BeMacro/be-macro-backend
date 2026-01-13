package com.bemacro.datasource.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.common.model.PageResponse;
import com.bemacro.datasource.model.dto.request.HistoryFilterRequest;
import com.bemacro.datasource.model.dto.response.DatasourceStatsResponse;
import com.bemacro.datasource.model.dto.response.HistoryResponse;
import com.bemacro.datasource.model.dto.response.TimelineResponse;
import com.bemacro.datasource.service.DatasourceHistoryService;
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
 *
 * Endpoints:
 * - GET /history              → Paginated & filtered history
 * - GET /history/stats        → Dashboard stats (Total Runs, Avg Duration, Success Rate)
 * - GET /history/timeline     → Timeline view (grouped by date)
 */
@RestController 
@RequestMapping("/api/v1/datasources/{datasourceId}/history")
@RequiredArgsConstructor
@Slf4j
public class DatasourceHistoryController {

    private final DatasourceHistoryService historyService;

    /**
     * Get paginated and filtered activity log.
     * All filter parameters are automatically bound to HistoryFilterRequest.
     *
     * @param datasourceId Datasource UUID
     * @param filter       Filter parameters (category, status, message, endpoint, dates, duration, pagination)
     */
    @GetMapping
    public ApiResponse<PageResponse<HistoryResponse>> getHistory(
            @PathVariable UUID datasourceId,
            @Valid @ModelAttribute HistoryFilterRequest filter) {

        PageResponse<HistoryResponse> response = historyService.getHistory(datasourceId, filter);
        return ApiResponse.success(response);
    }

    /**
     * Get stats for dashboard cards
     * - Total Runs (24h)
     * - Avg Duration
     * - Success Rate
     */
    @GetMapping("/stats")
    public ApiResponse<DatasourceStatsResponse> getStats(@PathVariable UUID datasourceId) {
        DatasourceStatsResponse stats = historyService.getStats(datasourceId);
        return ApiResponse.success(stats);
    }

    /**
     * Get timeline view (events grouped by date)
     */
    @GetMapping("/timeline")
    public ApiResponse<List<TimelineResponse>> getTimeline(@PathVariable UUID datasourceId) {
        List<TimelineResponse> timeline = historyService.getTimeline(datasourceId);
        return ApiResponse.success(timeline);
    }
}
