package com.bemacro.integration.bitbucket.application.service;

import com.bemacro.integration.bitbucket.application.handler.PipelinesDeploymentHandler;
import com.bemacro.integration.bitbucket.application.handler.PipelinesEnvironmentHandler;
import com.bemacro.integration.bitbucket.application.handler.PipelinesRunHandler;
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
import java.util.List;

/**
 * Bitbucket Pipelines CI/CD integration service.
 * Extends AbstractCicdIntegrationService for common CI/CD patterns.
 * Registered as "bitbucket_pipelines" for IntegrationAdapterRegistry and CI/CD adapter map.
 */
@Service("bitbucket_pipelines")
@Slf4j
public class BitbucketPipelinesService extends AbstractCicdIntegrationService {

    private static final String PLATFORM_NAME = "Bitbucket Pipelines";
    private static final String API_BASE_URL = "https://api.bitbucket.org";

    private final PipelinesDeploymentHandler pipelinesDeploymentHandler;
    private final PipelinesRunHandler pipelinesRunHandler;
    private final PipelinesEnvironmentHandler pipelinesEnvironmentHandler;

    public BitbucketPipelinesService(
            PipelinesDeploymentHandler pipelinesDeploymentHandler,
            PipelinesRunHandler pipelinesRunHandler,
            PipelinesEnvironmentHandler pipelinesEnvironmentHandler,
            IntegrationHttpClient httpClient,
            JsonResponseParser jsonParser) {
        super(httpClient, jsonParser);
        this.pipelinesDeploymentHandler = pipelinesDeploymentHandler;
        this.pipelinesRunHandler = pipelinesRunHandler;
        this.pipelinesEnvironmentHandler = pipelinesEnvironmentHandler;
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
        return url + "/2.0/user";
    }

    // ==================== INTERFACE IMPLEMENTATIONS ====================

    @Override
    public List<DeploymentResponse> fetchDeployments(String token, String url, String project,
                                                      String environment, Instant since, Instant until) {
        log.debug("Fetching Bitbucket Pipelines deployments for project: {}", project);
        return pipelinesDeploymentHandler.fetchDeployments(token, project, environment, since, until);
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                       Instant since, Instant until) {
        log.debug("Fetching Bitbucket Pipelines runs for project: {}", project);
        return pipelinesRunHandler.fetchPipelines(token, project, since, until);
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        log.debug("Listing Bitbucket Pipelines environments for project: {}", project);
        return pipelinesEnvironmentHandler.listEnvironments(token, project);
    }
}
