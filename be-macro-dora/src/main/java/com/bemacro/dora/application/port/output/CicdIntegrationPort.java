package com.bemacro.dora.application.port.output;

import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Port for CI/CD integration operations used by the DORA module.
 * Implemented by the integration layer adapter.
 */
public interface CicdIntegrationPort {

    List<DeploymentResponse> fetchDeployments(UUID datasourceId, String project, String environment, Instant since, Instant until);

    List<EnvironmentResponse> listEnvironments(UUID datasourceId, String project);
}
