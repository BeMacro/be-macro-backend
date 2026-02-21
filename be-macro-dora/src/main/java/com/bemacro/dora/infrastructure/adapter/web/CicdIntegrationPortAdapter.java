package com.bemacro.dora.infrastructure.adapter.web;

import com.bemacro.dora.application.port.output.CicdIntegrationPort;
import com.bemacro.integration.core.application.service.CicdIntegrationQueryService;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Adapter bridging DORA module's CicdIntegrationPort to integration-core's CicdIntegrationQueryService.
 */
@Component
@RequiredArgsConstructor
public class CicdIntegrationPortAdapter implements CicdIntegrationPort {

    private final CicdIntegrationQueryService cicdIntegrationQueryService;

    @Override
    public List<DeploymentResponse> fetchDeployments(UUID datasourceId, String project, String environment, Instant since, Instant until) {
        return cicdIntegrationQueryService.fetchDeployments(datasourceId, project, environment, since, until);
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(UUID datasourceId, String project) {
        return cicdIntegrationQueryService.listEnvironments(datasourceId, project);
    }
}
