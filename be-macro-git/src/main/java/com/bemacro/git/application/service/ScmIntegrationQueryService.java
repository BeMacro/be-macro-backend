package com.bemacro.git.application.service;

import com.bemacro.datasource.model.enums.SCMType;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.datasource.application.port.output.DatasourceQueryPort;
import com.bemacro.git.application.port.output.ScmIntegrationPort;
import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryVerificationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ScmIntegrationQueryService {

    private final DatasourceQueryPort datasourceQueryPort;
    private final Map<String, ScmIntegrationPort> scmAdapters;

    public List<OrganizationResponse> listOrganizations(UUID datasourceId) {
        ScmIntegrationPort adapter = resolveAdapter(datasourceId);
        return adapter.listOrganizations(datasourceQueryPort.getToken(datasourceId));
    }

    public List<RepositoryResponse> listRepositories(UUID datasourceId, String orgId, boolean isPersonal) {
        ScmIntegrationPort adapter = resolveAdapter(datasourceId);
        return adapter.listRepositories(datasourceQueryPort.getToken(datasourceId), orgId, isPersonal);
    }

    public List<RepositoryResponse> searchRepositories(UUID datasourceId, String orgId, String query, boolean isPersonal) {
        ScmIntegrationPort adapter = resolveAdapter(datasourceId);
        return adapter.searchRepositories(datasourceQueryPort.getToken(datasourceId), orgId, query, isPersonal);
    }

    public List<RepositoryResponse> listAccessibleRepositories(UUID datasourceId) {
        ScmIntegrationPort adapter = resolveAdapter(datasourceId);
        return adapter.listAccessibleRepositories(datasourceQueryPort.getToken(datasourceId));
    }

    public List<RepositoryResponse> searchAccessibleRepositories(UUID datasourceId, String query) {
        ScmIntegrationPort adapter = resolveAdapter(datasourceId);
        return adapter.searchAccessibleRepositories(datasourceQueryPort.getToken(datasourceId), query);
    }

    public RepositoryVerificationResponse verifyRepository(UUID datasourceId, String repositoryUrl) {
        ScmIntegrationPort adapter = resolveAdapter(datasourceId);
        return adapter.verifyRepository(datasourceQueryPort.getToken(datasourceId), repositoryUrl);
    }

    private ScmIntegrationPort resolveAdapter(UUID datasourceId) {
        SCMType scmType = datasourceQueryPort.getScmType(datasourceId);
        String key = ScmPlatformKeys.toAdapterKey(scmType);
        ScmIntegrationPort adapter = scmAdapters.get(key);
        Assert.notNull(adapter, ErrorCode.BAD_REQUEST, "error.scmAdapterNotFound");
        return adapter;
    }
}