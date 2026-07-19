package com.bemacro.dora.infrastructure.adapter.cicd.jenkins;

import com.bemacro.dora.application.service.cicd.AbstractCicdIntegrationService;
import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.dora.presentation.dto.cicd.EnvironmentResponse;
import com.bemacro.dora.presentation.dto.cicd.PipelineRunResponse;
import com.bemacro.http.client.EnrichmentExecutor;
import com.bemacro.http.client.IntegrationHttpClient;
import com.bemacro.http.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service("jenkins")
public class JenkinsService extends AbstractCicdIntegrationService {

    private final EnrichmentExecutor enrichmentExecutor;

    public JenkinsService(IntegrationHttpClient httpClient, JsonResponseParser jsonParser, EnrichmentExecutor enrichmentExecutor) {
        super(httpClient, jsonParser);
        this.enrichmentExecutor = enrichmentExecutor;
    }

    @Override
    protected String getPlatformName() {
        return "Jenkins";
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        String encoded = Base64.getEncoder().encodeToString(token.getBytes());
        headers.set("Authorization", "Basic " + encoded);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    @Override
    protected String getTestConnectionEndpoint(String baseUrl) {
        return baseUrl + "/api/json";
    }

    @Override
    public List<DeploymentResponse> fetchDeployments(String token, String url, String project,
                                                      String environment, Instant since, Instant until) {
        String jobPath = encodeJobPath(project);
        String buildsUrl = url + jobPath + "/api/json?tree=builds[number,result,timestamp,duration,url,actions[lastBuiltRevision[SHA1]]]";
        HttpHeaders headers = createAuthHeaders(token);

        return enrichmentExecutor.fetchSoftly("fetch Jenkins builds for job " + project, () -> {
            String response = httpClient.get(buildsUrl, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode builds = root.path("builds");

            if (!builds.isArray()) {
                return Collections.<DeploymentResponse>emptyList();
            }

            List<DeploymentResponse> deployments = new ArrayList<>();
            for (JsonNode build : builds) {
                DeploymentResponse deployment = JenkinsMappers.toBuild(build);
                if (isWithinTimeRange(deployment.startedAt(), since, until)) {
                    deployments.add(deployment);
                }
            }
            return deployments;
        }, Collections.emptyList());
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                       Instant since, Instant until) {
        String jobPath = encodeJobPath(project);
        String runsUrl = url + jobPath + "/wfapi/runs";
        HttpHeaders headers = createAuthHeaders(token);

        return enrichmentExecutor.fetchSoftly("fetch Jenkins pipeline runs for job " + project, () -> {
            String response = httpClient.get(runsUrl, headers);
            JsonNode runs = jsonParser.parse(response);

            if (!runs.isArray()) {
                return Collections.<PipelineRunResponse>emptyList();
            }

            List<PipelineRunResponse> pipelineRuns = new ArrayList<>();
            for (JsonNode run : runs) {
                PipelineRunResponse pipelineRun = JenkinsMappers.toPipelineRun(run, project);
                if (isWithinTimeRange(pipelineRun.startedAt(), since, until)) {
                    pipelineRuns.add(pipelineRun);
                }
            }
            return pipelineRuns;
        }, Collections.emptyList());
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        return Collections.emptyList();
    }

    private String encodeJobPath(String jobName) {
        String[] segments = jobName.split("/");
        StringBuilder path = new StringBuilder();
        for (String segment : segments) {
            path.append("/job/").append(segment);
        }
        return path.toString();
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