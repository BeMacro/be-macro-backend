package com.bemacro.datasource.infrastructure.adapter.integration;

import com.bemacro.datasource.application.service.DatasourceService;
import com.bemacro.datasource.domain.entity.Datasource;
import com.bemacro.datasource.model.enums.SCMType;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.application.port.output.IntegrationCicdPort;
import com.bemacro.integration.core.application.port.output.IntegrationPort;
import com.bemacro.integration.core.application.port.output.IntegrationScmPort;
import com.bemacro.integration.core.application.port.output.IntegrationSpecificationPort;
import com.bemacro.integration.core.application.port.output.DatasourceIntegrationPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Adapter implementing DatasourceIntegrationPort.
 * Bridges datasource module with integration-core without cyclic dependencies.
 */
@Component
@RequiredArgsConstructor
public class DatasourceIntegrationPortAdapter implements DatasourceIntegrationPort {

    private final DatasourceService datasourceService;
    private final IntegrationAdapterRegistry adapterRegistry;

    @Override
    public String getToken(UUID datasourceId) {
        String token = datasourceService.getToken(datasourceId);
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Token not found");
        }
        return token;
    }

    @Override
    public String getUrl(UUID datasourceId) {
        Datasource ds = datasourceService.getDatasourceEntity(datasourceId);
        if (ds.getUrl() == null || ds.getUrl().getValue() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Datasource URL is not configured");
        }
        return ds.getUrl().getValue();
    }

    @Override
    public IntegrationScmPort resolveScmAdapter(UUID datasourceId) {
        String addonId = resolveAddonId(datasourceId);
        IntegrationPort adapter = adapterRegistry.getAdapter(addonId);
        if (!(adapter instanceof IntegrationScmPort scm)) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Not an SCM adapter: " + addonId);
        }
        return scm;
    }

    @Override
    public IntegrationSpecificationPort resolveSpecificationAdapter(UUID datasourceId) {
        String addonId = resolveAddonId(datasourceId);
        IntegrationPort adapter = adapterRegistry.getAdapter(addonId);
        if (!(adapter instanceof IntegrationSpecificationPort spec)) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Not a Specification adapter: " + addonId);
        }
        return spec;
    }

    @Override
    public IntegrationCicdPort resolveCicdAdapter(UUID datasourceId) {
        String addonId = resolveAddonId(datasourceId);
        IntegrationPort adapter = adapterRegistry.getAdapter(addonId);
        if (!(adapter instanceof IntegrationCicdPort cicd)) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Not a CI/CD adapter: " + addonId);
        }
        return cicd;
    }

    private String resolveAddonId(UUID datasourceId) {
        Datasource ds = datasourceService.getDatasourceEntity(datasourceId);
        String addonId = ds.getAddonId();

        if (addonId == null || addonId.isBlank()) {
            SCMType type = ds.getScmType();
            if (type == null) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR, "No integration type configured");
            }
            addonId = type.getAdapterName();
        }
        return addonId;
    }
}
