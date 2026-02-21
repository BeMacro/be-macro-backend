package com.bemacro.integration.github.application.service;

import com.bemacro.integration.core.application.service.AbstractCicdIntegrationService;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.bemacro.integration.github.application.handler.DeploymentHandler;
import com.bemacro.integration.github.application.handler.EnvironmentHandler;
import com.bemacro.integration.github.application.handler.WorkflowRunHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * GitHub Actions CI/CD integration service.
 * Extends AbstractCicdIntegrationService for common CI/CD patterns.
 * Registered as "github_actions" for IntegrationAdapterRegistry and CI/CD adapter map.
 */
@Service("github_actions")
@Slf4j
public class GitHubActionsService extends AbstractCicdIntegrationService {

    private static final String PLATFORM_NAME = "GitHub Actions";
    private static final String API_BASE_URL = "https://api.github.com";

    private final DeploymentHandler deploymentHandler;
    private final WorkflowRunHandler workflowRunHandler;
    private final EnvironmentHandler environmentHandler;

    public GitHubActionsService(
            DeploymentHandler deploymentHandler,
            WorkflowRunHandler workflowRunHandler,
            EnvironmentHandler environmentHandler,
            IntegrationHttpClient httpClient,
            JsonResponseParser jsonParser) {
        super(httpClient, jsonParser);
        this.deploymentHandler = deploymentHandler;
        this.workflowRunHandler = workflowRunHandler;
        this.environmentHandler = environmentHandler;
    }

    // ==================== ABSTRACT METHOD IMPLEMENTATIONS ====================

    @Override
    protected String getPlatformName() {
        return PLATFORM_NAME;
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    @Override
    protected String getTestConnectionEndpoint(String baseUrl) {
        String url = (baseUrl != null && !baseUrl.isBlank()) ? baseUrl : API_BASE_URL;
        return url + "/user";
    }

    // ==================== INTERFACE IMPLEMENTATIONS ====================

    @Override
    public List<DeploymentResponse> fetchDeployments(String token, String url, String project,
                                                      String environment, Instant since, Instant until) {
        log.debug("Fetching GitHub Actions deployments for project: {}", project);
        return deploymentHandler.fetchDeployments(token, project, environment, since, until);
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                       Instant since, Instant until) {
        log.debug("Fetching GitHub Actions workflow runs for project: {}", project);
        return workflowRunHandler.fetchWorkflowRuns(token, project, since, until);
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        log.debug("Listing GitHub Actions environments for project: {}", project);
        return environmentHandler.listEnvironments(token, project);
    }
}
