package com.bemacro.dora.infrastructure.adapter.cicd.bitbucket;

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
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service("bitbucket_pipelines")
public class BitbucketPipelinesService extends AbstractCicdIntegrationService {

    private static final String BITBUCKET_API_URL = "https://api.bitbucket.org/2.0";

    private final IntegrationEngine engine;

    public BitbucketPipelinesService(IntegrationHttpClient httpClient,
                                     JsonResponseParser jsonParser,
                                     IntegrationEngine engine) {
        super(httpClient, jsonParser);
        this.engine = engine;
    }

    @Override
    protected String getPlatformName() {
        return "Bitbucket Pipelines";
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    @Override
    protected String getTestConnectionEndpoint(String baseUrl) {
        return BITBUCKET_API_URL + "/user";
    }

    @Override
    public List<DeploymentResponse> fetchDeployments(String token, String url, String project,
                                                      String environment, Instant since, Instant until) {
        String[] parts = IntegrationParseUtils.splitProject(project);
        String workspace = parts[0];
        String repoSlug = parts[1];

        FetchContext context = FetchContext.of(token, project, BITBUCKET_API_URL);

        List<DeploymentResponse> deployments = engine.fetch(
                BitbucketPipelinesPolicies.deployments(workspace, repoSlug), context);

        return deployments.stream()
                .filter(deployment -> matchesEnvironment(deployment, environment))
                .filter(deployment -> isWithinTimeRange(deployment.startedAt(), since, until))
                .toList();
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                       Instant since, Instant until) {
        String[] parts = IntegrationParseUtils.splitProject(project);
        String workspace = parts[0];
        String repoSlug = parts[1];

        FetchContext context = FetchContext.of(token, project, BITBUCKET_API_URL);

        List<PipelineRunResponse> runs = engine.fetch(
                BitbucketPipelinesPolicies.pipelineRuns(workspace, repoSlug), context);

        return runs.stream()
                .filter(run -> isWithinTimeRange(run.startedAt(), since, until))
                .toList();
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        String[] parts = IntegrationParseUtils.splitProject(project);
        String workspace = parts[0];
        String repoSlug = parts[1];

        FetchContext context = FetchContext.of(token, project, BITBUCKET_API_URL);

        return engine.fetch(
                BitbucketPipelinesPolicies.environments(workspace, repoSlug), context);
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