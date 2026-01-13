package com.bemacro.platform.datasource.controller;

import com.bemacro.common.model.ApiResponse;
import com.bemacro.integration.datasource.adapter.DatasourceIntegrationAdapter;
import com.bemacro.integration.datasource.model.TestConnectionRequest;
import com.bemacro.integration.datasource.model.TestConnectionResponse;
import com.bemacro.platform.datasource.registry.IntegrationAdapterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/datasources")
@RequiredArgsConstructor
@Slf4j
public class TestConnectionController {

    private final IntegrationAdapterRegistry adapterRegistry;

    @PostMapping("/test-connection")
    public ApiResponse<TestConnectionResponse> testConnection(@RequestBody TestConnectionRequest request) {
        log.info("Testing connection for addon: {}", request.getAddonId());

        DatasourceIntegrationAdapter adapter = adapterRegistry.getAdapter(request.getAddonId());
        TestConnectionResponse response = adapter.testConnection(request);

        return ApiResponse.success(response);
    }
}
