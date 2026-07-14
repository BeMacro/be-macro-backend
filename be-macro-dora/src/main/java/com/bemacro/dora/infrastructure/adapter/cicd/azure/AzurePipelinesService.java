package com.bemacro.dora.infrastructure.adapter.cicd.azure;

import com.bemacro.dora.application.service.cicd.AbstractCicdIntegrationService;
import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.dora.presentation.dto.cicd.EnvironmentResponse;
import com.bemacro.dora.presentation.dto.cicd.PipelineRunResponse;
import com.bemacro.http.engine.FetchContext;
import com.bemacro.http.engine.IntegrationEngine;
import com.bemacro.http.client.HeaderFactories;
import com.bemacro.http.client.IntegrationHttpClient;
import com.bemacro.http.parser.IntegrationParseUtils;
import com.bemacro.http.parser.JsonResponseParser;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service("azure_pipelines")
public class AzurePipelinesService extends AbstractCicdIntegrationService {

    private final IntegrationEngine engine;

    public AzurePipelinesService(IntegrationHttpClient httpClient,
                                 JsonResponseParser jsonParser,
                                 IntegrationEngine engine) {
        super(httpClient, jsonParser);
        this.engine = engine;
    }

    @Override
    protected String getPlatformName() {
        return "Azure Pipelines";
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        return HeaderFactories.basicAuth(token);
    }

    @Override
    protected String getTestConnectionEndpoint(String baseUrl) {
        return baseUrl + "/_apis/projects?api-version=7.0&$top=1";
    }

    @Override
    public List<DeploymentResponse> fetchDeployments(String token, String url, String project,
                                                      String environment, Instant since, Instant until) {
        String[] parts = IntegrationParseUtils.splitProject(project);
        String org = parts[0];
        String projectName = parts[1];

        FetchContext context = FetchContext.of(token, project, url);

        List<DeploymentResponse> deployments = engine.fetch(
                AzurePipelinesPolicies.deployments(org, projectName, since, until), context);

        return deployments.stream()
                .filter(deployment -> matchesEnvironment(deployment, environment))
                .toList();
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                       Instant since, Instant until) {
        String[] parts = IntegrationParseUtils.splitProject(project);
        String org = parts[0];
        String projectName = parts[1];

        FetchContext context = FetchContext.of(token, project, url);

        List<PipelineRunResponse> builds = engine.fetch(
                AzurePipelinesPolicies.builds(org, projectName), context);

        return builds.stream()
                .filter(run -> isWithinTimeRange(run.startedAt(), since, until))
                .toList();
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        String[] parts = IntegrationParseUtils.splitProject(project);
        String org = parts[0];
        String projectName = parts[1];

        FetchContext context = FetchContext.of(token, project, url);

        return engine.fetch(
                AzurePipelinesPolicies.environments(org, projectName), context);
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