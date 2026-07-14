package com.bemacro.dora.infrastructure.adapter.cicd.github;

import com.bemacro.dora.application.service.cicd.AbstractCicdIntegrationService;
import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.dora.presentation.dto.cicd.EnvironmentResponse;
import com.bemacro.dora.presentation.dto.cicd.PipelineRunResponse;
import com.bemacro.http.engine.FetchContext;
import com.bemacro.http.engine.IntegrationEngine;
import com.bemacro.http.client.IntegrationHttpClient;
import com.bemacro.http.parser.IntegrationParseUtils;
import com.bemacro.http.parser.JsonResponseParser;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service("github_actions")
public class GitHubActionsService extends AbstractCicdIntegrationService {

    private static final String DEFAULT_API_URL = "https://api.github.com";

    private final IntegrationEngine engine;

    public GitHubActionsService(IntegrationHttpClient httpClient,
                                JsonResponseParser jsonParser,
                                IntegrationEngine engine) {
        super(httpClient, jsonParser);
        this.engine = engine;
    }

    @Override
    protected String getPlatformName() {
        return "GitHub Actions";
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        return headers;
    }

    @Override
    protected String getTestConnectionEndpoint(String baseUrl) {
        String apiUrl = StringUtils.isNotBlank(baseUrl) ? baseUrl : DEFAULT_API_URL;
        return apiUrl + "/user";
    }

    @Override
    public List<DeploymentResponse> fetchDeployments(String token, String url, String project,
                                                      String environment, Instant since, Instant until) {
        String[] parts = IntegrationParseUtils.splitProject(project);
        String owner = parts[0];
        String repo = parts[1];
        String baseUrl = StringUtils.isNotBlank(url) ? url : DEFAULT_API_URL;

        FetchContext context = FetchContext.of(token, project, baseUrl);

        List<DeploymentResponse> deployments = engine.fetch(
                GitHubActionsPolicies.deployments(owner, repo), context);

        return deployments.stream()
                .filter(deployment -> matchesEnvironment(deployment, environment))
                .filter(deployment -> isWithinTimeRange(deployment.startedAt(), since, until))
                .toList();
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                       Instant since, Instant until) {
        String[] parts = IntegrationParseUtils.splitProject(project);
        String owner = parts[0];
        String repo = parts[1];
        String baseUrl = StringUtils.isNotBlank(url) ? url : DEFAULT_API_URL;

        FetchContext context = FetchContext.of(token, project, baseUrl);

        List<PipelineRunResponse> runs = engine.fetch(
                GitHubActionsPolicies.workflowRuns(owner, repo), context);

        return runs.stream()
                .filter(run -> isWithinTimeRange(run.startedAt(), since, until))
                .toList();
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        String[] parts = IntegrationParseUtils.splitProject(project);
        String owner = parts[0];
        String repo = parts[1];
        String baseUrl = StringUtils.isNotBlank(url) ? url : DEFAULT_API_URL;

        FetchContext context = FetchContext.of(token, project, baseUrl);

        return engine.fetch(GitHubActionsPolicies.environments(owner, repo), context);
    }

    private boolean matchesEnvironment(DeploymentResponse deployment, String environment) {
        if (StringUtils.isBlank(environment)) {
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