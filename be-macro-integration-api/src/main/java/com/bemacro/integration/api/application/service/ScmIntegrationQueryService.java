package com.bemacro.integration.api.application.service;

import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.infrastructure.adapter.integration.IntegrationAdapterRegistry;
import com.bemacro.datasource.model.enums.SCMType;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.adapter.IntegrationSourceCodeManagementAdapter;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Application service for SCM operations (organizations, repositories, verify).
 * Resolves datasource and token via {@link DatasourceService}, then delegates to the
 * appropriate adapter from {@link IntegrationAdapterRegistry}. No SCM logic in datasource module.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ScmIntegrationQueryService {

    private final DatasourceService datasourceService;
    private final IntegrationAdapterRegistry adapterRegistry;

    public List<OrganizationResponse> listOrganizations(UUID datasourceId) {
        var ctx = resolveContext(datasourceId);
        return ctx.adapter().listOrganizations(ctx.token());
    }

    public List<RepositoryResponse> listRepositories(UUID datasourceId, String orgId, boolean isPersonal) {
        var ctx = resolveContext(datasourceId);
        return ctx.adapter().listRepositories(ctx.token(), orgId, isPersonal);
    }

    public List<RepositoryResponse> searchRepositories(UUID datasourceId, String orgId, String query, boolean isPersonal) {
        var ctx = resolveContext(datasourceId);
        return ctx.adapter().searchRepositories(ctx.token(), orgId, query, isPersonal);
    }

    public List<RepositoryResponse> listAccessibleRepositories(UUID datasourceId) {
        var ctx = resolveContext(datasourceId);
        return ctx.adapter().listAccessibleRepositories(ctx.token());
    }

    public List<RepositoryResponse> searchAccessibleRepositories(UUID datasourceId, String query) {
        var ctx = resolveContext(datasourceId);
        return ctx.adapter().searchAccessibleRepositories(ctx.token(), query);
    }

    public RepositoryVerificationResponse verifyRepository(UUID datasourceId, String repositoryUrl) {
        var ctx = resolveContext(datasourceId);
        return ctx.adapter().verifyRepository(ctx.token(), repositoryUrl);
    }

    private ScmContext resolveContext(UUID datasourceId) {
        Datasource datasource = datasourceService.getDatasourceEntity(datasourceId);
        String token = datasourceService.getToken(datasourceId);
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Token not found for datasource");
        }
        String addonId = addonIdFrom(datasource);
        IntegrationAdapter adapter = adapterRegistry.getAdapter(addonId);
        if (!(adapter instanceof IntegrationSourceCodeManagementAdapter scmAdapter)) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                    "Datasource addon is not an SCM adapter: " + addonId);
        }
        return new ScmContext(token, scmAdapter);
    }

    private static String addonIdFrom(Datasource datasource) {
        if (datasource.getAddonId() != null && !datasource.getAddonId().isBlank()) {
            return datasource.getAddonId();
        }
        SCMType type = datasource.getScmType();
        if (type == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Datasource has no SCM type or addon id");
        }
        return type == SCMType.AZURE_DEVOPS ? "azure" : type.name().toLowerCase();
    }

    private record ScmContext(String token, IntegrationSourceCodeManagementAdapter adapter) {}
}
