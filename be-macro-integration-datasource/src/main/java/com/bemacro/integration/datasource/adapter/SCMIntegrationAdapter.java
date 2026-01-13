package com.bemacro.integration.datasource.adapter;

/**
 * Extended interface for SCM-specific integrations
 */
public interface SCMIntegrationAdapter extends DatasourceIntegrationAdapter {

import java.util.List;
import java.util.Map;

/**
 * Extended interface for SCM-specific integrations
 */
public interface SCMIntegrationAdapter extends DatasourceIntegrationAdapter {

    // Simplistic return type for now, just strings or a generic map.
    // Ideally we return a list of domain models, but for decoupling we might return
    // DTOs defined in datasource module.
    // Let's return List<Map<String, Object>> for generic data or define simplistic
    // models in datasource module.
    // For MVP fast implementation, let's return void and log, or return count.
    // Better: return a summary.

    int fetchAndSaveRepositories(Map<String, String> credentials, Object sharedContext); // sharedContext could be used
                                                                                         // to pass services if needed?
                                                                                         // No, adapter should be
                                                                                         // standalone or use provided
                                                                                         // context.

    // Actually, the Platform manages persistence. The Adapter should Fetch and
    // RETURN data.
    // Let's define a Generic SCMRepository DTO in datasource module.

    List<Map<String, Object>> fetchRepositories(Map<String, String> credentials);
}
