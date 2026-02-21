package com.bemacro.integration.jenkins.application.handler;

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
 * Handler for fetching pipeline runs from Jenkins Pipeline Workflow API (wfapi).
 * Uses the Blue Ocean compatible wfapi endpoint to get pipeline stage details.
 *
 * <p>Endpoint: GET {baseUrl}/job/{jobName}/wfapi/runs
 *
 * <p>Each pipeline run contains stages (stageFlowNodes) with:
 * <ul>
 *   <li>name - stage name</li>
 *   <li>status - SUCCESS, FAILED, IN_PROGRESS, etc.</li>
 *   <li>startTimeMillis - start time in Unix millis</li>
 *   <li>durationMillis - duration in milliseconds</li>
 * </ul>
 */
@Slf4j
@Component("jenkinsPipelineHandler")
@RequiredArgsConstructor
public class JenkinsPipelineHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch pipeline runs for a Jenkins Pipeline job using the wfapi.
     *
     * @param baseUrl the Jenkins base URL
     * @param headers the pre-configured auth headers
     * @param jobName the Jenkins job name (project parameter)
     * @param since   fetch runs after this timestamp (null = no lower bound)
     * @param until   fetch runs before this timestamp (null = no upper bound)
     * @return list of pipeline run responses
     */
    public List<PipelineRunResponse> fetchPipelineRuns(String baseUrl, HttpHeaders headers, String jobName,
                                                        Instant since, Instant until) {
        if (jobName == null || jobName.isBlank()) {
            log.error("Job name is required for fetching Jenkins pipeline runs");
            return Collections.emptyList();
        }

        List<PipelineRunResponse> runs = new ArrayList<>();

        try {
            String encodedJobName = encodeJobName(jobName);
            String url = baseUrl + "/job/" + encodedJobName + "/wfapi/runs";

            log.debug("Fetching Jenkins pipeline runs from: {}", url);
            String response = httpClient.get(url, headers);
            JsonNode runsArray = jsonParser.parse(response);

            if (!runsArray.isArray() || runsArray.isEmpty()) {
                log.debug("No pipeline runs found for job: {}", jobName);
                return Collections.emptyList();
            }

            for (JsonNode runNode : runsArray) {
                PipelineRunResponse run = parsePipelineRun(runNode, jobName);
                if (run == null) {
                    continue;
                }

                // Filter by date range
                if (since != null && run.startedAt() != null && run.startedAt().isBefore(since)) {
                    break;
                }
                if (until != null && run.startedAt() != null && run.startedAt().isAfter(until)) {
                    continue;
                }

                runs.add(run);
            }

        } catch (Exception e) {
            log.error("Failed to fetch Jenkins pipeline runs for job: {}", jobName, e);
        }

        log.info("Fetched {} pipeline runs for Jenkins job: {}", runs.size(), jobName);
        return runs;
    }

    private PipelineRunResponse parsePipelineRun(JsonNode node, String jobName) {
        try {
            String id = jsonParser.getString(node, "id");
            String name = jsonParser.getString(node, "name", jobName);
            String status = mapPipelineStatus(jsonParser.getString(node, "status"));

            long startTimeMillis = node.path("startTimeMillis").asLong(0);
            long endTimeMillis = node.path("endTimeMillis").asLong(0);
            long durationMillis = node.path("durationMillis").asLong(0);

            Instant startedAt = startTimeMillis > 0 ? Instant.ofEpochMilli(startTimeMillis) : null;
            Instant completedAt;
            if (endTimeMillis > 0) {
                completedAt = Instant.ofEpochMilli(endTimeMillis);
            } else if (startTimeMillis > 0 && durationMillis > 0) {
                completedAt = Instant.ofEpochMilli(startTimeMillis + durationMillis);
            } else {
                completedAt = null;
            }

            List<PipelineStageResponse> stages = parseStages(node);

            return new PipelineRunResponse(
                    id,
                    name,
                    status,
                    startedAt,
                    completedAt,
                    null,   // commitSha - not directly available in wfapi
                    null,   // branch - not directly available in wfapi
                    null,   // triggerType - not directly available in wfapi
                    stages
            );
        } catch (Exception e) {
            log.warn("Failed to parse Jenkins pipeline run node", e);
            return null;
        }
    }

    private List<PipelineStageResponse> parseStages(JsonNode runNode) {
        List<PipelineStageResponse> stages = new ArrayList<>();

        JsonNode stageNodes = runNode.get("stages");
        if (stageNodes == null || !stageNodes.isArray()) {
            return stages;
        }

        for (JsonNode stageNode : stageNodes) {
            try {
                String stageName = jsonParser.getString(stageNode, "name");
                String stageStatus = mapPipelineStatus(jsonParser.getString(stageNode, "status"));
                long stageStartMillis = stageNode.path("startTimeMillis").asLong(0);
                long stageDurationMillis = stageNode.path("durationMillis").asLong(0);

                Instant stageStartedAt = stageStartMillis > 0 ? Instant.ofEpochMilli(stageStartMillis) : null;
                Instant stageCompletedAt = (stageStartMillis > 0 && stageDurationMillis > 0)
                        ? Instant.ofEpochMilli(stageStartMillis + stageDurationMillis)
                        : null;

                stages.add(new PipelineStageResponse(stageName, stageStatus, stageStartedAt, stageCompletedAt));
            } catch (Exception e) {
                log.warn("Failed to parse Jenkins pipeline stage node", e);
            }
        }

        return stages;
    }

    /**
     * Map Jenkins pipeline status to canonical status.
     * Jenkins wfapi uses: SUCCESS, FAILED, IN_PROGRESS, PAUSED_PENDING_INPUT, NOT_EXECUTED, ABORTED.
     */
    private String mapPipelineStatus(String status) {
        if (status == null) {
            return "unknown";
        }
        return switch (status.toUpperCase()) {
            case "SUCCESS" -> "success";
            case "FAILED" -> "failure";
            case "IN_PROGRESS" -> "in_progress";
            case "PAUSED_PENDING_INPUT" -> "pending";
            case "NOT_EXECUTED" -> "skipped";
            case "ABORTED" -> "cancelled";
            default -> status.toLowerCase();
        };
    }

    /**
     * Encode job name for URL usage. Handles folder-style job names.
     */
    private String encodeJobName(String jobName) {
        if (jobName.contains("/")) {
            return jobName.replace("/", "/job/");
        }
        return jobName;
    }
}
