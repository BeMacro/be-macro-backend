package com.bemacro.server.adapter;

import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.enums.IntegrationType;
import com.bemacro.git.application.port.output.DatasourcePort;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;

/**
 * Adapter implementing DatasourcePort for be-macro-git module.
 * Bridges git module to datasource module.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DatasourceAdapter implements DatasourcePort {

    private final DatasourceService datasourceService;
    private final ObjectMapper objectMapper;

    @Override
    public IntegrationType getIntegrationType(UUID datasourceId) {
        Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
        return datasource.getIntegrationType();
    }

    @Override
    public String getToken(UUID datasourceId) {
        return datasourceService.getToken(datasourceId);
    }

    @Override
    public Map<String, String> getCredentials(UUID datasourceId) {
        Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
        String credentialsJson = datasource.getCredentialsJson();
        if (credentialsJson == null || credentialsJson.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(credentialsJson, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            log.error("Failed to parse credentials JSON for datasource: {}", datasourceId, e);
            return Collections.emptyMap();
        }
    }
}
