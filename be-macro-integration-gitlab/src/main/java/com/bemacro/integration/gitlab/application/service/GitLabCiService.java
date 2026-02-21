package com.bemacro.integration.gitlab.application.service;

import com.bemacro.integration.core.application.service.AbstractCicdIntegrationService;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.bemacro.integration.gitlab.application.handler.CiDeploymentHandler;
import com.bemacro.integration.gitlab.application.handler.CiEnvironmentHandler;
import com.bemacro.integration.gitlab.application.handler.CiPipelineHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * GitLab CI/CD integration service.
 * Extends AbstractCicdIntegrationService for common CI/CD patterns.
 * Registered as "gitlab_ci" for IntegrationAdapterRegistry and CI/CD adapter map.
 */
@Service("gitlab_ci")
@Slf4j
public class GitLabCiService extends AbstractCicdIntegrationService {

    private static final String PLATFORM_NAME = "GitLab CI";

    private final CiDeploymentHandler ciDeploymentHandler;
    private final CiPipelineHandler ciPipelineHandler;
    private final CiEnvironmentHandler ciEnvironmentHandler;

    public GitLabCiService(
            CiDeploymentHandler ciDeploymentHandler,
            CiPipelineHandler ciPipelineHandler,
            CiEnvironmentHandler ciEnvironmentHandler,
            IntegrationHttpClient httpClient,
            JsonResponseParser jsonParser) {
        super(httpClient, jsonParser);
        this.ciDeploymentHandler = ciDeploymentHandler;
        this.ciPipelineHandler = ciPipelineHandler;
        this.ciEnvironmentHandler = ciEnvironmentHandler;
    }

    // ==================== ABSTRACT METHOD IMPLEMENTATIONS ====================

    @Override
    protected String getPlatformName() {
        return PLATFORM_NAME;
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("PRIVATE-TOKEN", token);
        return headers;
    }

    @Override
    protected String getTestConnectionEndpoint(String baseUrl) {
        String url = (baseUrl != null && !baseUrl.isBlank()) ? baseUrl : "https://gitlab.com";
        return url + "/api/v4/user";
    }

    // ==================== INTERFACE IMPLEMENTATIONS ====================

    @Override
    public List<DeploymentResponse> fetchDeployments(String token, String url, String project,
                                                      String environment, Instant since, Instant until) {
        log.debug("Fetching GitLab CI deployments for project: {}", project);
        String baseUrl = (url != null && !url.isBlank()) ? url : "https://gitlab.com";
        return ciDeploymentHandler.fetchDeployments(token, baseUrl, project, environment, since, until);
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                       Instant since, Instant until) {
        log.debug("Fetching GitLab CI pipelines for project: {}", project);
        String baseUrl = (url != null && !url.isBlank()) ? url : "https://gitlab.com";
        return ciPipelineHandler.fetchPipelines(token, baseUrl, project, since, until);
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        log.debug("Listing GitLab CI environments for project: {}", project);
        String baseUrl = (url != null && !url.isBlank()) ? url : "https://gitlab.com";
        return ciEnvironmentHandler.listEnvironments(token, baseUrl, project);
    }
}
