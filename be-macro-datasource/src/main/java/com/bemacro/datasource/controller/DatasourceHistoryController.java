package com.bemacro.datasource.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.model.dto.response.HistoryResponse;
import com.bemacro.datasource.model.dto.response.TimelineResponse;
import com.bemacro.datasource.model.enums.HistoryCategory;
import com.bemacro.datasource.service.DatasourceHistoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/datasources/{datasourceId}/history")
@RequiredArgsConstructor
@Slf4j
public class DatasourceHistoryController {
    
    private final DatasourceHistoryService historyService;
    
    @GetMapping
    public ApiResponse<List<HistoryResponse>> getHistory(
            @PathVariable UUID datasourceId,
            @RequestParam(required = false) HistoryCategory category) {
        
        List<HistoryResponse> history = historyService.getHistory(datasourceId, category);
        return ApiResponse.success(history);
    }
    
    @GetMapping("/timeline")
    public ApiResponse<List<TimelineResponse>> getTimeline(@PathVariable UUID datasourceId) {
        List<TimelineResponse> timeline = historyService.getTimeline(datasourceId);
        return ApiResponse.success(timeline);
    }
}
