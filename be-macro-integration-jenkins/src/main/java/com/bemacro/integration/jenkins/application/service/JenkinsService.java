package com.bemacro.integration.jenkins.application.service;

import com.bemacro.integration.core.application.service.AbstractCicdIntegrationService;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.bemacro.integration.jenkins.application.handler.JenkinsBuildHandler;
import com.bemacro.integration.jenkins.application.handler.JenkinsConnectionHandler;
import com.bemacro.integration.jenkins.application.handler.JenkinsPipelineHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

/**
 * Jenkins CI/CD integration service.
 * Extends AbstractCicdIntegrationService for common CI/CD patterns.
 * Registered as "jenkins" for IntegrationAdapterRegistry (matches SCMType.JENKINS.adapterName).
 *
 * <p>Authentication: Jenkins uses Basic Auth with Base64(username:apiToken).
 * The token parameter received from the integration framework contains the API token.
 * The username is embedded in the token as "username:apiToken" format for the CI/CD port methods.
 *
 * <p>CSRF Protection: Before write operations, a crumb must be fetched from /crumbIssuer/api/json.
 */
@Service("jenkins")
@Slf4j
public class JenkinsService extends AbstractCicdIntegrationService {

    private static final String PLATFORM_NAME = "Jenkins";

    private final JenkinsConnectionHandler connectionHandler;
    private final JenkinsBuildHandler buildHandler;
    private final JenkinsPipelineHandler pipelineHandler;

    public JenkinsService(
            JenkinsConnectionHandler connectionHandler,
            JenkinsBuildHandler buildHandler,
            JenkinsPipelineHandler pipelineHandler,
            IntegrationHttpClient httpClient,
            JsonResponseParser jsonParser) {
        super(httpClient, jsonParser);
        this.connectionHandler = connectionHandler;
        this.buildHandler = buildHandler;
        this.pipelineHandler = pipelineHandler;
    }

    // ==================== ABSTRACT METHOD IMPLEMENTATIONS ====================

    @Override
    protected String getPlatformName() {
        return PLATFORM_NAME;
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        // Token is expected in "username:apiToken" format for CI/CD port methods
        HttpHeaders headers = new HttpHeaders();
        String encoded = Base64.getEncoder().encodeToString(token.getBytes());
        headers.set("Authorization", "Basic " + encoded);
        return headers;
    }

    @Override
    protected String getTestConnectionEndpoint(String baseUrl) {
        return baseUrl + "/api/json";
    }

    // ==================== INTERFACE IMPLEMENTATIONS ====================

    @Override
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Jenkins connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    @Override
    public List<DeploymentResponse> fetchDeployments(String token, String url, String project,
                                                      String environment, Instant since, Instant until) {
        log.debug("Fetching Jenkins builds (as deployments) for job: {}", project);
        HttpHeaders headers = createAuthHeaders(token);
        List<DeploymentResponse> deployments = buildHandler.fetchBuilds(url, headers, project, since, until);

        // Filter by environment if specified (though Jenkins doesn't have native environments)
        if (environment != null && !environment.isBlank()) {
            log.debug("Environment filter '{}' applied but Jenkins has no native environments", environment);
        }

        return deployments;
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                        Instant since, Instant until) {
        log.debug("Fetching Jenkins pipeline runs for job: {}", project);
        HttpHeaders headers = createAuthHeaders(token);
        return pipelineHandler.fetchPipelineRuns(url, headers, project, since, until);
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        log.debug("Listing Jenkins environments for job: {} (Jenkins has no native environments)", project);
        // Jenkins doesn't have native environments
        return Collections.emptyList();
    }
}
