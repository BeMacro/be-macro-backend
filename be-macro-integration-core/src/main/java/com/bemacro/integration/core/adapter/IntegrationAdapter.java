package com.bemacro.integration.core.adapter;

import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;

/**
 * Base interface for all integration adapters.
 * Only the common capability (test connection) lives here.
 * <p>
 * Specialized adapters extend this:
 * <ul>
 *   <li>{@link IntegrationSourceCodeManagementAdapter} – SCM: repos, commits, PRs, organizations</li>
 *   <li>{@link IntegrationSpecificationAdapter} – specification: projects, boards, board config, raw work items</li>
 * </ul>
 * Integration modules implement one or both according to their domain (e.g. GitHub = base + SCM; Jira = base + specification).
 */
public interface IntegrationAdapter {

    /**
     * Test connection with provided credentials.
     * No settings or business state; integration only calls the platform and returns the result.
     */
    TestConnectionResponse testConnection(TestConnectionRequest request);
}
