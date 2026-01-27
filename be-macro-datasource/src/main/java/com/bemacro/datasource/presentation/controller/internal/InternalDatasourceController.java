package com.bemacro.datasource.presentation.controller.internal;

import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.dto.response.DatasourceMetadataResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;

/**
 * Internal controller for inter-module communication via Feign.
 */
@RestController
@RequestMapping("/api/v1/internal/datasources")
@RequiredArgsConstructor
@Slf4j
public class InternalDatasourceController {

    private final DatasourceService datasourceService;

    @GetMapping("/{datasourceId}/credentials")
    public Map<String, String> getDatasourceCredentials(@PathVariable UUID datasourceId) {
        log.debug("Internal request for credentials: {}", datasourceId);
        try {
            // Reusing existing logic but returning raw map.
            // In a real microservice this would need careful security.
            String token = datasourceService.getToken(datasourceId);
            return Collections.singletonMap("token", token);
        } catch (Exception e) {
            log.error("Failed to fetch credentials internally", e);
            throw e;
        }
    }

    @GetMapping("/{datasourceId}/metadata")
    public DatasourceMetadataResponse getDatasourceMetadata(@PathVariable UUID datasourceId) {
        log.debug("Internal request for metadata: {}", datasourceId);
        Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
        return DatasourceMetadataResponse.builder()
                .integrationType(datasource.getIntegrationType())
                .build();
    }
}
