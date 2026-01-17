package com.bemacro.integration.core.adapter;

import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;

/**
 * Base interface for all integration adapters.
 */
public interface IntegrationAdapter {

    /**
     * Test connection with provided credentials.
     */
    TestConnectionResponse testConnection(TestConnectionRequest request);
}
