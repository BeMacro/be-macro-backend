package com.bemacro.datasource.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.common.model.PageResponse;
import com.bemacro.datasource.model.dto.request.HistoryFilterRequest;
import com.bemacro.datasource.model.dto.response.DatasourceStatsResponse;
import com.bemacro.datasource.model.dto.response.HistoryResponse;
import com.bemacro.datasource.model.dto.response.TimelineResponse;
import com.bemacro.datasource.model.enums.HistoryCategory;
import com.bemacro.datasource.model.enums.HistoryStatus;
import com.bemacro.datasource.service.DatasourceHistoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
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
     * Get paginated and filtered activity log
     *
     * Query params:
     * - category: ACTIVITY | CONNECTION | ALL
     * - status: SUCCESS | FAILURE | IN_PROGRESS
     * - message: search text
     * - endpoint: search text
     * - startDate: ISO instant
     * - endDate: ISO instant
     * - minDuration: minimum duration in ms
     * - maxDuration: maximum duration in ms
     * - sortBy: occurredAt | durationMs | status
     * - sortDirection: ASC | DESC
     * - page: page number (0-indexed)
     * - size: page size (default 10, max 100)
     */
    @GetMapping
    public ApiResponse<PageResponse<HistoryResponse>> getHistory(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) HistoryCategory category,
            @RequestParam(required = false) HistoryStatus status,
            @RequestParam(required = false) String message,
            @RequestParam(required = false) String endpoint,
            @RequestParam(required = false) Instant startDate,
            @RequestParam(required = false) Instant endDate,
            @RequestParam(required = false) Long minDuration,
            @RequestParam(required = false) Long maxDuration,
            @RequestParam(defaultValue = "occurredAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        HistoryFilterRequest filter = new HistoryFilterRequest();
        filter.setCategory(category);
        filter.setStatus(status);
        filter.setMessage(message);
        filter.setEndpoint(endpoint);
        filter.setStartDate(startDate);
        filter.setEndDate(endDate);
        filter.setMinDuration(minDuration);
        filter.setMaxDuration(maxDuration);
        filter.setSortBy(sortBy);
        filter.setSortDirection(sortDirection);
        filter.setPage(page);
        filter.setSize(size);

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
