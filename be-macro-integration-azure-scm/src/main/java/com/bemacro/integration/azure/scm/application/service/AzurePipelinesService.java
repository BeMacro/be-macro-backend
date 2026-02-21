package com.bemacro.integration.azure.scm.application.service;

import com.bemacro.integration.azure.scm.application.handler.PipelineDeploymentHandler;
import com.bemacro.integration.azure.scm.application.handler.PipelineEnvironmentHandler;
import com.bemacro.integration.azure.scm.application.handler.PipelineRunHandler;
import com.bemacro.integration.core.application.service.AbstractCicdIntegrationService;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Base64;
import java.util.List;

/**
 * Azure Pipelines CI/CD integration service.
 * Extends AbstractCicdIntegrationService for common CI/CD patterns.
 * Registered as "azure_pipelines" for IntegrationAdapterRegistry and CI/CD adapter map.
 */
@Service("azure_pipelines")
@Slf4j
public class AzurePipelinesService extends AbstractCicdIntegrationService {

    private static final String PLATFORM_NAME = "Azure Pipelines";

    private final PipelineDeploymentHandler pipelineDeploymentHandler;
    private final PipelineRunHandler pipelineRunHandler;
    private final PipelineEnvironmentHandler pipelineEnvironmentHandler;

    public AzurePipelinesService(
            PipelineDeploymentHandler pipelineDeploymentHandler,
            PipelineRunHandler pipelineRunHandler,
            PipelineEnvironmentHandler pipelineEnvironmentHandler,
            IntegrationHttpClient httpClient,
            JsonResponseParser jsonParser) {
        super(httpClient, jsonParser);
        this.pipelineDeploymentHandler = pipelineDeploymentHandler;
        this.pipelineRunHandler = pipelineRunHandler;
        this.pipelineEnvironmentHandler = pipelineEnvironmentHandler;
    }

    // ==================== ABSTRACT METHOD IMPLEMENTATIONS ====================

    @Override
    protected String getPlatformName() {
        return PLATFORM_NAME;
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        String encodedToken = Base64.getEncoder().encodeToString((":" + token).getBytes());
        headers.set("Authorization", "Basic " + encodedToken);
        return headers;
    }

    @Override
    protected String getTestConnectionEndpoint(String baseUrl) {
        // Azure DevOps profile endpoint for connection validation
        return "https://app.vssps.visualstudio.com/_apis/profile/profiles/me?api-version=7.0";
    }

    // ==================== INTERFACE IMPLEMENTATIONS ====================

    @Override
    public List<DeploymentResponse> fetchDeployments(String token, String url, String project,
                                                      String environment, Instant since, Instant until) {
        log.debug("Fetching Azure Pipelines deployments for project: {}", project);
        return pipelineDeploymentHandler.fetchDeployments(token, project, environment, since, until);
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                       Instant since, Instant until) {
        log.debug("Fetching Azure Pipelines builds for project: {}", project);
        return pipelineRunHandler.fetchBuilds(token, project, since, until);
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        log.debug("Listing Azure Pipelines environments for project: {}", project);
        return pipelineEnvironmentHandler.listEnvironments(token, project);
    }
}
