package com.bemacro.datasource.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.dto.response.DatasourceResponse;
import com.bemacro.datasource.service.DatasourceService;
import com.bemacro.integration.datasource.model.TestConnectionResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller for datasource CRUD and connection operations
 * 
 * Endpoints:
 * - POST / → Create new datasource
 * - GET / → List all datasources
 * - GET /{id} → Get datasource by ID
 * - DELETE /{id} → Delete datasource
 * - POST /{id}/test-connection → Test connection (also triggers sync if
 * successful)
 */
@RestController
@RequestMapping("/api/v1/datasources")
@RequiredArgsConstructor
@Slf4j
public class DatasourceController {

    private final DatasourceService datasourceService;

    @PostMapping
    public ApiResponse<DatasourceResponse> create(@Valid @RequestBody CreateDatasourceRequest request) {
        DatasourceResponse response = datasourceService.create(request);
        return ApiResponse.success(response);
    }

    @GetMapping("/{id}")
    public ApiResponse<DatasourceResponse> getById(@PathVariable UUID id) {
        DatasourceResponse response = datasourceService.getById(id);
        return ApiResponse.success(response);
    }

    @GetMapping
    public ApiResponse<List<DatasourceResponse>> getAll() {
        List<DatasourceResponse> responses = datasourceService.getAll();
        return ApiResponse.success(responses);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable UUID id) {
        datasourceService.delete(id);
        return ApiResponse.success(null);
    }

    /**
     * Test connection to the datasource.
     * If successful, also triggers a sync operation.
     */
    @PostMapping("/{id}/test-connection")
    public ApiResponse<TestConnectionResponse> testConnection(@PathVariable UUID id) {
        TestConnectionResponse response = datasourceService.testConnection(id);
        return ApiResponse.success(response);
    }
}
