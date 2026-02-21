package com.bemacro.integration.github.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.PipelineRunResponse;
import com.bemacro.integration.core.presentation.model.cicd.PipelineStageResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Handler for fetching workflow runs from GitHub Actions API.
 * Uses /repos/{owner}/{repo}/actions/runs endpoint.
 */
@Slf4j
@Component("githubWorkflowRunHandler")
@RequiredArgsConstructor
public class WorkflowRunHandler {

    private static final String API_BASE_URL = "https://api.github.com";
    private static final int PAGE_SIZE = 100;

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch workflow runs for a GitHub repository.
     *
     * @param token   GitHub personal access token
     * @param project owner/repo format
     * @param since   fetch runs created after this timestamp
     * @param until   fetch runs created before this timestamp
     * @return list of pipeline run responses
     */
    public List<PipelineRunResponse> fetchWorkflowRuns(String token, String project,
                                                        Instant since, Instant until) {
        String[] parts = splitProject(project);
        if (parts == null) {
            log.error("Invalid project format '{}', expected 'owner/repo'", project);
            return Collections.emptyList();
        }

        String owner = parts[0];
        String repo = parts[1];
        List<PipelineRunResponse> runs = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        int page = 1;
        boolean hasMore = true;

        while (hasMore) {
            try {
                StringBuilder urlBuilder = new StringBuilder(API_BASE_URL)
                        .append("/repos/").append(owner).append("/").append(repo)
                        .append("/actions/runs?per_page=").append(PAGE_SIZE)
                        .append("&page=").append(page);

                if (since != null) {
                    urlBuilder.append("&created=>").append(since.toString());
                }

                String response = httpClient.get(urlBuilder.toString(), headers);
                JsonNode responseNode = jsonParser.parse(response);
                JsonNode workflowRuns = responseNode.get("workflow_runs");

                if (workflowRuns == null || !workflowRuns.isArray() || workflowRuns.isEmpty()) {
                    hasMore = false;
                    continue;
                }

                for (JsonNode runNode : workflowRuns) {
                    Instant createdAt = parseTimestamp(jsonParser.getString(runNode, "created_at"));

                    // Filter by until date
                    if (until != null && createdAt != null && createdAt.isAfter(until)) {
                        continue;
                    }

                    PipelineRunResponse run = parseWorkflowRun(runNode);
                    if (run != null) {
                        runs.add(run);
                    }
                }

                if (workflowRuns.size() < PAGE_SIZE) {
                    hasMore = false;
                } else {
                    page++;
                }

            } catch (Exception e) {
                log.error("Failed to fetch GitHub workflow runs page {} for {}", page, project, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} workflow runs for {}", runs.size(), project);
        return runs;
    }

    private PipelineRunResponse parseWorkflowRun(JsonNode node) {
        try {
            String externalId = String.valueOf(node.get("id").asLong());
            String pipelineName = jsonParser.getString(node, "name");
            String status = mapStatus(
                    jsonParser.getString(node, "status"),
                    jsonParser.getString(node, "conclusion")
            );
            Instant startedAt = parseTimestamp(jsonParser.getString(node, "run_started_at"));
            Instant completedAt = parseTimestamp(jsonParser.getString(node, "updated_at"));
            String commitSha = jsonParser.getString(node, "head_sha");
            String branch = jsonParser.getString(node, "head_branch");
            String triggerType = jsonParser.getString(node, "event");

            // GitHub Actions doesn't return stages in the runs list endpoint
            List<PipelineStageResponse> stages = Collections.emptyList();

            return new PipelineRunResponse(
                    externalId,
                    pipelineName,
                    status,
                    startedAt,
                    completedAt,
                    commitSha,
                    branch,
                    triggerType,
                    stages
            );
        } catch (Exception e) {
            log.warn("Failed to parse workflow run node", e);
            return null;
        }
    }

    private String mapStatus(String status, String conclusion) {
        if ("completed".equalsIgnoreCase(status)) {
            if (conclusion != null) {
                return conclusion; // success, failure, cancelled, skipped, etc.
            }
            return "completed";
        }
        return status != null ? status : "unknown"; // queued, in_progress, etc.
    }

    private String[] splitProject(String project) {
        if (project == null || !project.contains("/")) {
            return null;
        }
        String[] parts = project.split("/", 2);
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return null;
        }
        return parts;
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
        headers.setBearerAuth(token);
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        return headers;
    }
}
