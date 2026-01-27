package com.bemacro.ai.infrastructure.adapter.client;

import com.bemacro.datasource.model.dto.response.DatasourceMetadataResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;
import java.util.UUID;

@FeignClient(name = "be-macro-datasource", url = "${application.server.url:http://localhost:8080}")
public interface AiDatasourceClient {

    @GetMapping("/api/v1/internal/datasources/{datasourceId}/credentials")
    Map<String, String> getCredentials(@PathVariable("datasourceId") UUID datasourceId);

    @GetMapping("/api/v1/internal/datasources/{datasourceId}/metadata")
    DatasourceMetadataResponse getMetadata(@PathVariable("datasourceId") UUID datasourceId);
}
