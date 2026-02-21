package com.bemacro.integration.core.application.port.output;

import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;

import java.time.Instant;
import java.util.List;

/**
 * Port for CI/CD integrations (GitHub Actions, GitLab CI, Azure Pipelines, Bitbucket Pipelines, Jenkins).
 * All implementations return canonical types regardless of source platform.
 */
public interface IntegrationCicdPort extends IntegrationPort {

    /**
     * Fetch deployments from the CI/CD platform.
     *
     * @param token       authentication token
     * @param url         base URL of the platform
     * @param project     project/repo identifier (platform-specific)
     * @param environment environment filter (null = all environments)
     * @param since       fetch deployments after this timestamp (for incremental sync)
     * @param until       fetch deployments before this timestamp
     * @return list of deployment responses
     */
    List<DeploymentResponse> fetchDeployments(
        String token, String url,
        String project,
        String environment,
        Instant since,
        Instant until
    );

    /**
     * Fetch pipeline runs from the CI/CD platform.
     *
     * @param token   authentication token
     * @param url     base URL of the platform
     * @param project project/repo identifier
     * @param since   fetch runs after this timestamp
     * @param until   fetch runs before this timestamp
     * @return list of pipeline run responses
     */
    List<PipelineRunResponse> fetchPipelineRuns(
        String token, String url,
        String project,
        Instant since,
        Instant until
    );

    /**
     * List available environments for a project.
     *
     * @param token   authentication token
     * @param url     base URL of the platform
     * @param project project/repo identifier
     * @return list of environment responses
     */
    List<EnvironmentResponse> listEnvironments(
        String token, String url,
        String project
    );
}
