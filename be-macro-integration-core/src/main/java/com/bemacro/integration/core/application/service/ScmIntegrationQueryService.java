package com.bemacro.integration.core.application.service;

import com.bemacro.integration.core.application.port.output.DatasourceIntegrationPort;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.RepositoryVerificationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Query service for SCM integration operations.
 * Resolves datasource and delegates to the appropriate SCM adapter.
 */
@Service
@RequiredArgsConstructor
public class ScmIntegrationQueryService {

    private final DatasourceIntegrationPort datasourceIntegrationPort;

    public List<OrganizationResponse> listOrganizations(UUID datasourceId) {
        return datasourceIntegrationPort.resolveScmAdapter(datasourceId)
                .listOrganizations(datasourceIntegrationPort.getToken(datasourceId));
    }

    public List<RepositoryResponse> listRepositories(UUID datasourceId, String orgId, boolean isPersonal) {
        return datasourceIntegrationPort.resolveScmAdapter(datasourceId)
                .listRepositories(datasourceIntegrationPort.getToken(datasourceId), orgId, isPersonal);
    }

    public List<RepositoryResponse> searchRepositories(UUID datasourceId, String orgId, String query, boolean isPersonal) {
        return datasourceIntegrationPort.resolveScmAdapter(datasourceId)
                .searchRepositories(datasourceIntegrationPort.getToken(datasourceId), orgId, query, isPersonal);
    }

    public List<RepositoryResponse> listAccessibleRepositories(UUID datasourceId) {
        return datasourceIntegrationPort.resolveScmAdapter(datasourceId)
                .listAccessibleRepositories(datasourceIntegrationPort.getToken(datasourceId));
    }

    public List<RepositoryResponse> searchAccessibleRepositories(UUID datasourceId, String query) {
        return datasourceIntegrationPort.resolveScmAdapter(datasourceId)
                .searchAccessibleRepositories(datasourceIntegrationPort.getToken(datasourceId), query);
    }

    public RepositoryVerificationResponse verifyRepository(UUID datasourceId, String repositoryUrl) {
        return datasourceIntegrationPort.resolveScmAdapter(datasourceId)
                .verifyRepository(datasourceIntegrationPort.getToken(datasourceId), repositoryUrl);
    }
}
