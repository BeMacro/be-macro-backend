package com.bemacro.integration.cicd.jenkins;

import com.bemacro.integration.core.application.service.AbstractCicdIntegrationService;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.IntegrationParseUtils;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.bemacro.integration.core.presentation.model.cicd.EnvironmentResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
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

    public JenkinsService(IntegrationHttpClient httpClient, JsonResponseParser jsonParser) {
        super(httpClient, jsonParser);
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

        try {
            String response = httpClient.get(buildsUrl, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode builds = root.path("builds");

            if (!builds.isArray()) {
                return Collections.emptyList();
            }

            List<DeploymentResponse> deployments = new ArrayList<>();
            for (JsonNode build : builds) {
                DeploymentResponse deployment = JenkinsMappers.toBuild(build);
                if (isWithinTimeRange(deployment.startedAt(), since, until)) {
                    deployments.add(deployment);
                }
            }
            return deployments;
        } catch (Exception e) {
            log.error("Failed to fetch Jenkins builds for job: {}", project, e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<PipelineRunResponse> fetchPipelineRuns(String token, String url, String project,
                                                       Instant since, Instant until) {
        String jobPath = encodeJobPath(project);
        String runsUrl = url + jobPath + "/wfapi/runs";
        HttpHeaders headers = createAuthHeaders(token);

        try {
            String response = httpClient.get(runsUrl, headers);
            JsonNode runs = jsonParser.parse(response);

            if (!runs.isArray()) {
                return Collections.emptyList();
            }

            List<PipelineRunResponse> pipelineRuns = new ArrayList<>();
            for (JsonNode run : runs) {
                PipelineRunResponse pipelineRun = JenkinsMappers.toPipelineRun(run, project);
                if (isWithinTimeRange(pipelineRun.startedAt(), since, until)) {
                    pipelineRuns.add(pipelineRun);
                }
            }
            return pipelineRuns;
        } catch (Exception e) {
            log.error("Failed to fetch Jenkins pipeline runs for job: {}", project, e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<EnvironmentResponse> listEnvironments(String token, String url, String project) {
        // Jenkins has no native environment concept
        return Collections.emptyList();
    }

    /**
     * Encode folder-based job paths: "folder/job" becomes "/job/folder/job/job"
     */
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
