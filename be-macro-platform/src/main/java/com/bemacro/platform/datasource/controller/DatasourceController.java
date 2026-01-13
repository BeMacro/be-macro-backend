package com.bemacro.platform.datasource.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.platform.datasource.dto.request.CreateDatasourceRequest;
import com.bemacro.platform.datasource.dto.response.DatasourceResponse;
import com.bemacro.platform.datasource.service.DatasourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/datasources")
@RequiredArgsConstructor
@Slf4j
public class DatasourceController {

    private final DatasourceService datasourceService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DatasourceResponse> create(@Valid @RequestBody CreateDatasourceRequest request) {
        log.info("Received create datasource request: {}", request.getName());
        DatasourceResponse response = datasourceService.create(request);
        return ApiResponse.success(response);
    }

    @GetMapping("/{id}")
    public ApiResponse<DatasourceResponse> getById(@PathVariable UUID id) {
        log.info("Received get datasource request: {}", id);
        DatasourceResponse response = datasourceService.getById(id);
        return ApiResponse.success(response);
    }

    @GetMapping
    public ApiResponse<List<DatasourceResponse>> list() {
        log.info("Received list datasources request");
        List<DatasourceResponse> response = datasourceService.findAll();
        return ApiResponse.success(response);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        log.info("Received delete datasource request: {}", id);
        datasourceService.delete(id);
    }
}
