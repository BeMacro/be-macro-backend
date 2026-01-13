package com.bemacro.integration.datasource.adapter;

import java.util.List;
import java.util.Map;

/**
 * Extended interface for SCM-specific integrations
 */
public interface SCMIntegrationAdapter extends DatasourceIntegrationAdapter {

    List<Map<String, Object>> fetchRepositories(Map<String, String> credentials);
}
