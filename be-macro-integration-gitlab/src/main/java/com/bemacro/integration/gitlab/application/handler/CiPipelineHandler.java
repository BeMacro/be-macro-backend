package com.bemacro.integration.gitlab.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineStageResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Handler for fetching pipelines from GitLab CI API.
 * Uses /api/v4/projects/{id}/pipelines endpoint.
 */
@Slf4j
@Component("gitlabCiPipelineHandler")
@RequiredArgsConstructor
public class CiPipelineHandler {

    private static final int PAGE_SIZE = 100;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch pipelines for a GitLab project.
     *
     * @param token   GitLab personal access token
     * @param baseUrl GitLab instance base URL
     * @param project project ID or URL-encoded path
     * @param since   fetch pipelines updated after this timestamp
     * @param until   fetch pipelines updated before this timestamp
     * @return list of pipeline run responses
     */
    public List<PipelineRunResponse> fetchPipelines(String token, String baseUrl, String project,
                                                     Instant since, Instant until) {
        String encodedProject = URLEncoder.encode(project, StandardCharsets.UTF_8);
        List<PipelineRunResponse> pipelines = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        int page = 1;
        boolean hasMore = true;

        while (hasMore) {
            try {
                StringBuilder urlBuilder = new StringBuilder(baseUrl)
                        .append("/api/v4/projects/").append(encodedProject)
                        .append("/pipelines?per_page=").append(PAGE_SIZE)
                        .append("&order_by=updated_at&sort=desc")
                        .append("&page=").append(page);

                if (since != null) {
                    urlBuilder.append("&updated_after=").append(since.toString());
                }
                if (until != null) {
                    urlBuilder.append("&updated_before=").append(until.toString());
                }

                String response = httpClient.get(urlBuilder.toString(), headers);
                JsonNode pipelineArray = jsonParser.parse(response);

                if (!pipelineArray.isArray() || pipelineArray.isEmpty()) {
                    hasMore = false;
                    continue;
                }

                for (JsonNode pipelineNode : pipelineArray) {
                    PipelineRunResponse pipeline = parsePipeline(pipelineNode, baseUrl,
                            encodedProject, token, headers);
                    if (pipeline != null) {
                        pipelines.add(pipeline);
                    }
                }

                if (pipelineArray.size() < PAGE_SIZE) {
                    hasMore = false;
                } else {
                    page++;
                }

            } catch (Exception e) {
                log.error("Failed to fetch GitLab pipelines page {} for project {}", page, project, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} pipelines for project {}", pipelines.size(), project);
        return pipelines;
    }

    private PipelineRunResponse parsePipeline(JsonNode node, String baseUrl,
                                               String encodedProject, String token,
                                               HttpHeaders headers) {
        try {
            long pipelineId = node.get("id").asLong();
            String externalId = String.valueOf(pipelineId);
            String status = jsonParser.getString(node, "status");
            String ref = jsonParser.getString(node, "ref");
            String sha = jsonParser.getString(node, "sha");
            Instant createdAt = parseTimestamp(jsonParser.getString(node, "created_at"));
            Instant updatedAt = parseTimestamp(jsonParser.getString(node, "updated_at"));
            String source = jsonParser.getString(node, "source");

            // Fetch pipeline jobs to build stages
            List<PipelineStageResponse> stages = fetchPipelineJobs(
                    baseUrl, encodedProject, pipelineId, headers);

            return new PipelineRunResponse(
                    externalId,
                    ref, // pipeline name is the ref/branch in GitLab
                    status,
                    createdAt,
                    updatedAt,
                    sha,
                    ref,
                    source, // push, web, api, schedule, trigger, etc.
                    stages
            );
        } catch (Exception e) {
            log.warn("Failed to parse GitLab pipeline node", e);
            return null;
        }
    }

    private List<PipelineStageResponse> fetchPipelineJobs(String baseUrl, String encodedProject,
                                                           long pipelineId, HttpHeaders headers) {
        List<PipelineStageResponse> stages = new ArrayList<>();
        try {
            String url = baseUrl + "/api/v4/projects/" + encodedProject
                    + "/pipelines/" + pipelineId + "/jobs?per_page=100";

            String response = httpClient.get(url, headers);
            JsonNode jobArray = jsonParser.parse(response);

            if (jobArray.isArray()) {
                for (JsonNode jobNode : jobArray) {
                    String name = jsonParser.getString(jobNode, "stage");
                    String jobName = jsonParser.getString(jobNode, "name");
                    String displayName = (name != null ? name + ": " : "") + (jobName != null ? jobName : "");
                    String jobStatus = jsonParser.getString(jobNode, "status");
                    Instant startedAt = parseTimestamp(jsonParser.getString(jobNode, "started_at"));
                    Instant finishedAt = parseTimestamp(jsonParser.getString(jobNode, "finished_at"));

                    stages.add(new PipelineStageResponse(displayName, jobStatus, startedAt, finishedAt));
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch jobs for pipeline {}", pipelineId, e);
        }
        return stages;
    }

    private Instant parseTimestamp(String timestamp) {
        if (timestamp == null || timestamp.isBlank()) return null;
        try {
            return Instant.parse(timestamp);
        } catch (Exception e) {
            log.warn("Failed to parse timestamp: {}", timestamp);
            return null;
        }
    }

    private HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("PRIVATE-TOKEN", token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
