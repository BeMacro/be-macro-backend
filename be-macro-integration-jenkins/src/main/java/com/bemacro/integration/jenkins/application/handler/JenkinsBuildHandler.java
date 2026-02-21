package com.bemacro.integration.jenkins.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handler for fetching builds from Jenkins API.
 * Jenkins builds are mapped to DeploymentResponse as Jenkins builds represent "deployments".
 *
 * <p>Uses the Jenkins job API:
 * GET {baseUrl}/job/{jobName}/api/json?tree=builds[number,result,timestamp,duration,displayName,url,changeSet[items[commitId]]]
 *
 * <p>Jenkins result values:
 * <ul>
 *   <li>SUCCESS - Build completed successfully</li>
 *   <li>FAILURE - Build failed</li>
 *   <li>UNSTABLE - Build completed with test failures</li>
 *   <li>ABORTED - Build was manually aborted</li>
 *   <li>null - Build is still in progress</li>
 * </ul>
 */
@Slf4j
@Component("jenkinsBuildHandler")
@RequiredArgsConstructor
public class JenkinsBuildHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch builds (as deployments) for a Jenkins job.
     *
     * @param baseUrl the Jenkins base URL
     * @param headers the pre-configured auth headers
     * @param jobName the Jenkins job name (project parameter)
     * @param since   fetch builds after this timestamp (null = no lower bound)
     * @param until   fetch builds before this timestamp (null = no upper bound)
     * @return list of deployment responses mapped from Jenkins builds
     */
    public List<DeploymentResponse> fetchBuilds(String baseUrl, HttpHeaders headers, String jobName,
                                                  Instant since, Instant until) {
        if (jobName == null || jobName.isBlank()) {
            log.error("Job name is required for fetching Jenkins builds");
            return Collections.emptyList();
        }

        List<DeploymentResponse> deployments = new ArrayList<>();

        try {
            String encodedJobName = encodeJobName(jobName);
            String url = baseUrl + "/job/" + encodedJobName
                    + "/api/json?tree=builds[number,result,timestamp,duration,displayName,url,changeSet[items[commitId]]]";

            log.debug("Fetching Jenkins builds from: {}", url);
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode builds = root.get("builds");

            if (builds == null || !builds.isArray() || builds.isEmpty()) {
                log.debug("No builds found for job: {}", jobName);
                return Collections.emptyList();
            }

            for (JsonNode buildNode : builds) {
                DeploymentResponse deployment = parseBuild(buildNode, jobName);
                if (deployment == null) {
                    continue;
                }

                // Filter by date range
                if (since != null && deployment.startedAt() != null && deployment.startedAt().isBefore(since)) {
                    // Builds are ordered newest first, so once we pass 'since' we can stop
                    break;
                }
                if (until != null && deployment.startedAt() != null && deployment.startedAt().isAfter(until)) {
                    continue;
                }

                deployments.add(deployment);
            }

        } catch (Exception e) {
            log.error("Failed to fetch Jenkins builds for job: {}", jobName, e);
        }

        log.info("Fetched {} builds for Jenkins job: {}", deployments.size(), jobName);
        return deployments;
    }

    private DeploymentResponse parseBuild(JsonNode node, String jobName) {
        try {
            int buildNumber = jsonParser.getInt(node, "number");
            String result = jsonParser.getString(node, "result", null);
            long timestampMillis = node.get("timestamp").asLong();
            long durationMillis = node.get("duration").asLong();
            String displayName = jsonParser.getString(node, "displayName", "#" + buildNumber);
            String buildUrl = jsonParser.getString(node, "url", "");

            Instant startedAt = Instant.ofEpochMilli(timestampMillis);
            Instant completedAt = durationMillis > 0 ? Instant.ofEpochMilli(timestampMillis + durationMillis) : null;

            String status = mapBuildResult(result);
            String commitSha = extractCommitSha(node);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("buildNumber", buildNumber);
            metadata.put("buildUrl", buildUrl);
            metadata.put("displayName", displayName);
            if (result != null) {
                metadata.put("jenkinsResult", result);
            }

            return new DeploymentResponse(
                    String.valueOf(buildNumber),
                    null, // Jenkins doesn't have native environments
                    status,
                    startedAt,
                    completedAt,
                    commitSha,
                    jobName,    // pipelineName = job name
                    String.valueOf(buildNumber), // pipelineRunId
                    null,       // triggeredBy - not available in this API tree
                    metadata
            );
        } catch (Exception e) {
            log.warn("Failed to parse Jenkins build node", e);
            return null;
        }
    }

    /**
     * Map Jenkins build result to a canonical deployment status.
     *
     * @param result the Jenkins result string (SUCCESS, FAILURE, UNSTABLE, ABORTED, or null)
     * @return canonical status string
     */
    private String mapBuildResult(String result) {
        if (result == null) {
            return "in_progress";
        }
        return switch (result.toUpperCase()) {
            case "SUCCESS" -> "success";
            case "FAILURE" -> "failure";
            case "UNSTABLE" -> "unstable";
            case "ABORTED" -> "cancelled";
            default -> result.toLowerCase();
        };
    }

    /**
     * Extract commit SHA from changeSet items.
     * Returns the first commit ID if available.
     */
    private String extractCommitSha(JsonNode buildNode) {
        try {
            JsonNode changeSet = buildNode.get("changeSet");
            if (changeSet != null && changeSet.has("items")) {
                JsonNode items = changeSet.get("items");
                if (items.isArray() && !items.isEmpty()) {
                    return jsonParser.getString(items.get(0), "commitId");
                }
            }
        } catch (Exception e) {
            log.trace("No commit SHA found in changeSet");
        }
        return null;
    }

    /**
     * Encode job name for URL usage. Handles folder-style job names (folder/job -> job/folder/job/jobName).
     */
    private String encodeJobName(String jobName) {
        if (jobName.contains("/")) {
            // Jenkins folder jobs: "folder/jobName" -> "folder/job/jobName"
            return jobName.replace("/", "/job/");
        }
        return jobName;
    }
}
