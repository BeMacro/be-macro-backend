package com.bemacro.ai.application.port.output;

import com.bemacro.datasource.model.enums.IntegrationType;

import java.util.UUID;

public interface AiDatasourcePort {
    IntegrationType getIntegrationType(UUID datasourceId);
    String getToken(UUID datasourceId);
}
