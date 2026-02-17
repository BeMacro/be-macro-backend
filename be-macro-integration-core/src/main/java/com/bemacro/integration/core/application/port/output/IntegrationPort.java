package com.bemacro.integration.core.application.port.output;

import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;

/**
 * Base port interface for all integrations.
 * Specialized ports extend this:
 * <ul>
 *   <li>{@link IntegrationScmPort} – SCM: repos, PRs, organizations</li>
 *   <li>{@link IntegrationSpecificationPort} – specification: projects, boards, work items</li>
 * </ul>
 */
public interface IntegrationPort {

    /**
     * Test connection with provided credentials.
     */
    TestConnectionResponse testConnection(TestConnectionRequest request);
}
