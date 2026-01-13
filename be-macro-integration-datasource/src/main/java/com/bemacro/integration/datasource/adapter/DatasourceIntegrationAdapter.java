package com.bemacro.integration.datasource.adapter;

import com.bemacro.integration.datasource.model.IntegrationMetadata;
import com.bemacro.integration.datasource.model.TestConnectionRequest;
import com.bemacro.integration.datasource.model.TestConnectionResponse;

public interface DatasourceIntegrationAdapter {

    /**
     * Unique identifier for the integration (e.g. "github", "gitlab")
     */
    String getAddonId();

    /**
     * Metadata about the integration capabilities
     */
    IntegrationMetadata getMetadata();

    /**
     * Test connection with provided credentials
     */
    TestConnectionResponse testConnection(TestConnectionRequest request);
}
