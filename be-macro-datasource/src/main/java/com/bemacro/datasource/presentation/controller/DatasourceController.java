package com.bemacro.datasource.presentation.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.datasource.application.service.DatasourceConnectionService;
import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.model.dto.request.CreateDatasourceRequest;
import com.bemacro.datasource.model.dto.response.DatasourceResponse;
import com.bemacro.datasource.model.enums.IntegrationCategory;
import com.bemacro.http.model.TestConnectionResponse;
import com.bemacro.identity.model.security.RequirePermission;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller for datasource CRUD and connection operations
 */
@RestController
@RequestMapping("/api/v1/datasources")
@RequiredArgsConstructor
@Slf4j
public class DatasourceController {

    private final DatasourceService datasourceService;
    private final DatasourceConnectionService connectionService;

    @PostMapping
    @RequirePermission("datasource.manage")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DatasourceResponse> create(@Valid @RequestBody CreateDatasourceRequest request) {
        DatasourceResponse response = datasourceService.create(request);
        return ApiResponse.success(response);
    }

    @PutMapping("/{id}")
    @RequirePermission("datasource.manage")
    public ApiResponse<DatasourceResponse> update(@PathVariable UUID id,
            @Valid @RequestBody com.bemacro.datasource.model.dto.request.UpdateDatasourceRequest request) {
        DatasourceResponse response = datasourceService.update(id, request);
        return ApiResponse.success(response);
    }

    @GetMapping("/{id}")
    @RequirePermission("datasource.view")
    public ApiResponse<DatasourceResponse> getById(@PathVariable UUID id) {
        DatasourceResponse response = datasourceService.getById(id);
        return ApiResponse.success(response);
    }

    @GetMapping
    @RequirePermission("datasource.view")
    public ApiResponse<List<DatasourceResponse>> getAll(
            @RequestParam(required = false) IntegrationCategory category) {
        List<DatasourceResponse> responses = category != null
                ? datasourceService.getAllByCategory(category)
                : datasourceService.getAll();
        return ApiResponse.success(responses);
    }

    @DeleteMapping("/{id}")
    @RequirePermission("datasource.manage")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        datasourceService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/test-connection")
    @RequirePermission("datasource.manage")
    public ApiResponse<TestConnectionResponse> testConnection(@PathVariable UUID id) {
        TestConnectionResponse response = connectionService.testConnection(id);
        return ApiResponse.success(response);
    }

    @PostMapping("/test-new-connection")
    @RequirePermission("datasource.manage")
    public ApiResponse<TestConnectionResponse> testNewConnection(@Valid @RequestBody CreateDatasourceRequest request) {
        TestConnectionResponse response = connectionService.testNewConnection(request);
        return ApiResponse.success(response);
    }
}
