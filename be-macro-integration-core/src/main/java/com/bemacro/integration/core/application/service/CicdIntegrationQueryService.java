package com.bemacro.integration.core.application.service;

import com.bemacro.integration.core.application.port.output.DatasourceIntegrationPort;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Query service for CI/CD integration operations.
 * Resolves datasource and delegates to the appropriate CI/CD adapter.
 */
@Service
@RequiredArgsConstructor
public class CicdIntegrationQueryService {

    private final DatasourceIntegrationPort datasourceIntegrationPort;

    public List<DeploymentResponse> fetchDeployments(UUID datasourceId, String project, String environment, Instant since, Instant until) {
        return datasourceIntegrationPort.resolveCicdAdapter(datasourceId)
                .fetchDeployments(
                        datasourceIntegrationPort.getToken(datasourceId),
                        datasourceIntegrationPort.getUrl(datasourceId),
                        project, environment, since, until
                );
    }

    public List<PipelineRunResponse> fetchPipelineRuns(UUID datasourceId, String project, Instant since, Instant until) {
        return datasourceIntegrationPort.resolveCicdAdapter(datasourceId)
                .fetchPipelineRuns(
                        datasourceIntegrationPort.getToken(datasourceId),
                        datasourceIntegrationPort.getUrl(datasourceId),
                        project, since, until
                );
    }

    public List<EnvironmentResponse> listEnvironments(UUID datasourceId, String project) {
        return datasourceIntegrationPort.resolveCicdAdapter(datasourceId)
                .listEnvironments(
                        datasourceIntegrationPort.getToken(datasourceId),
                        datasourceIntegrationPort.getUrl(datasourceId),
                        project
                );
    }
}
