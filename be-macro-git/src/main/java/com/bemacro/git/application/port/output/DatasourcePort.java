package com.bemacro.git.application.port.output;

import com.bemacro.datasource.model.enums.IntegrationType;

import java.util.Map;
import java.util.UUID;

/**
 * Output port for datasource operations.
 * Implemented by adapter in be-macro-server module.
 */
public interface DatasourcePort {
    
    /**
     * Get datasource Integration type.
     */
    IntegrationType getIntegrationType(UUID datasourceId);
    
    /**
     * Get authentication token for datasource.
     */
    String getToken(UUID datasourceId);
    
    /**
     * Get all credentials for datasource.
     */
    Map<String, String> getCredentials(UUID datasourceId);
}
