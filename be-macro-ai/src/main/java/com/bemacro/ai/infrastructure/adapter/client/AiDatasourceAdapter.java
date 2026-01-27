package com.bemacro.ai.infrastructure.adapter.client;

import com.bemacro.ai.application.port.output.AiDatasourcePort;
import com.bemacro.datasource.model.enums.IntegrationType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AiDatasourceAdapter implements AiDatasourcePort {

    private final AiDatasourceClient datasourceClient;

    @Override
    public IntegrationType getIntegrationType(UUID datasourceId) {
        return datasourceClient.getMetadata(datasourceId).getIntegrationType();
    }

    @Override
    public String getToken(UUID datasourceId) {
        Map<String, String> credentials = datasourceClient.getCredentials(datasourceId);
        return credentials.get("token");
    }
}
