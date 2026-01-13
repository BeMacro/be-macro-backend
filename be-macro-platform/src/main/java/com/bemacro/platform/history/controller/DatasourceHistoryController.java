package com.bemacro.platform.history.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.platform.history.dto.HistoryResponse;
import com.bemacro.platform.history.service.DatasourceHistoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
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
    public ApiResponse<List<HistoryResponse>> getHistory(@PathVariable UUID datasourceId) {
        List<HistoryResponse> history = historyService.getHistory(datasourceId);
        return ApiResponse.success(history);
    }
}
