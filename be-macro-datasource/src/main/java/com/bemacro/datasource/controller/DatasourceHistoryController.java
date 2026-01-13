package com.bemacro.datasource.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.model.dto.request.HistoryFilterRequest;
import com.bemacro.datasource.model.dto.response.DatasourceStatsResponse;
import com.bemacro.datasource.model.dto.response.HistoryPageResponse;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/datasources/{datasourceId}/history")
@RequiredArgsConstructor
@Slf4j
public class DatasourceHistoryController {

    private final DatasourceHistoryService historyService;

    @GetMapping
    public ApiResponse<HistoryPageResponse> getHistory(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) HistoryCategory category,
            @RequestParam(required = false) HistoryStatus status,
            @RequestParam(required = false) String message,
            @RequestParam(required = false) String endpoint,
            @RequestParam(defaultValue = "occurredAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        HistoryFilterRequest filter = new HistoryFilterRequest();
        filter.setCategory(category);
        filter.setStatus(status);
        filter.setMessage(message);
        filter.setEndpoint(endpoint);
        filter.setSortBy(sortBy);
        filter.setSortDirection(sortDirection);
        filter.setPage(page);
        filter.setSize(size);

        HistoryPageResponse response = historyService.getHistory(datasourceId, filter);
        return ApiResponse.success(response);
    }

    @GetMapping("/stats")
    public ApiResponse<DatasourceStatsResponse> getStats(@PathVariable UUID datasourceId) {
        DatasourceStatsResponse stats = historyService.getStats(datasourceId);
        return ApiResponse.success(stats);
    }

    @GetMapping("/timeline")
    public ApiResponse<List<TimelineResponse>> getTimeline(@PathVariable UUID datasourceId) {
        List<TimelineResponse> timeline = historyService.getTimeline(datasourceId);
        return ApiResponse.success(timeline);
    }
}
