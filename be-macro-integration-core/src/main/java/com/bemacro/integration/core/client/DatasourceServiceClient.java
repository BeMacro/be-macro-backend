package com.bemacro.integration.core.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;
import java.util.UUID;

/**
 * Feign client to access Datasource service.
 * Used by integration modules to fetch credentials independently.
 */
@FeignClient(name = "be-macro-server", contextId = "datasourceClient", url = "${application.server.url:http://localhost:8080}")
public interface DatasourceServiceClient {

    @GetMapping("/api/v1/internal/datasources/{datasourceId}/credentials")
    Map<String, String> getDatasourceCredentials(@PathVariable("datasourceId") UUID datasourceId);
}
