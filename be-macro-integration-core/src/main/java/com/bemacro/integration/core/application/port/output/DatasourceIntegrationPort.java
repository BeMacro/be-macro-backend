package com.bemacro.integration.core.application.port.output;

import java.util.UUID;

/**
 * Port for datasource operations required by integration layer.
 * Implemented in datasource module to avoid cyclic dependencies.
 */
public interface DatasourceIntegrationPort {

    String getToken(UUID datasourceId);

    String getUrl(UUID datasourceId);

    IntegrationScmPort resolveScmAdapter(UUID datasourceId);

    IntegrationSpecificationPort resolveSpecificationAdapter(UUID datasourceId);

    IntegrationCicdPort resolveCicdAdapter(UUID datasourceId);
}
