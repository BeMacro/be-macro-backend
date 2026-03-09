package com.bemacro.integration.cicd.gitlab;

import com.bemacro.integration.core.application.service.AbstractCicdIntegrationService;
import com.bemacro.integration.core.infrastructure.engine.FetchContext;
import com.bemacro.integration.core.infrastructure.engine.IntegrationEngine;
import com.bemacro.integration.core.infrastructure.http.HeaderFactories;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

@Slf4j
@Service("gitlab_ci")
public class GitLabCiService extends AbstractCicdIntegrationService {

    private final IntegrationEngine engine;

    public GitLabCiService(IntegrationHttpClient httpClient,
                           JsonResponseParser jsonParser,
                           IntegrationEngine engine) {
        super(httpClient, jsonParser);
        this.engine = engine;
    }

    @Override
    protected String getPlatformName() {
        return "GitLab CI";
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        return HeaderFactories.privateToken(token);
    }

    @Override
    protected String getTestConnectionEndpoint(String baseUrl) {
        return baseUrl + "/api/v4/user";
    }

    @Override
    public List<DeploymentResponse> fetchDeployments(String token, String url, String project,
                                                      String environment, Instant since, Instant until) {
        String encodedProject = encodeProjectPath(project);
        FetchContext context = FetchContext.of(token, project, url);

        List<DeploymentResponse> deployments = engine.fetch(
                GitLabCiPolicies.deployments(url, encodedProject), context);

        return deployments.stream()
                .filter(deployment -> matchesEnvironment(deployment, environment))
                .filter(deployment -> isWithinTimeRange(deployment.startedAt(), since, until))
                .toList();
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                       Instant since, Instant until) {
        String encodedProject = encodeProjectPath(project);
        FetchContext context = FetchContext.of(token, project, url);

        List<PipelineRunResponse> pipelines = engine.fetch(
                GitLabCiPolicies.pipelines(url, encodedProject), context);

        return pipelines.stream()
                .filter(run -> isWithinTimeRange(run.startedAt(), since, until))
                .toList();
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        String encodedProject = encodeProjectPath(project);
        FetchContext context = FetchContext.of(token, project, url);

        return engine.fetch(GitLabCiPolicies.environments(url, encodedProject), context);
    }

    private String encodeProjectPath(String project) {
        return URLEncoder.encode(project, StandardCharsets.UTF_8);
    }

    private boolean matchesEnvironment(DeploymentResponse deployment, String environment) {
        if (environment == null || environment.isBlank()) {
            return true;
        }
        return environment.equalsIgnoreCase(deployment.environment());
    }

    private boolean isWithinTimeRange(Instant timestamp, Instant since, Instant until) {
        if (timestamp == null) {
            return true;
        }
        if (since != null && timestamp.isBefore(since)) {
            return false;
        }
        return until == null || !timestamp.isAfter(until);
    }
}
