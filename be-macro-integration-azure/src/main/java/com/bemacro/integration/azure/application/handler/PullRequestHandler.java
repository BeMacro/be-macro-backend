package com.bemacro.integration.azure.application.handler;

import com.bemacro.integration.azure.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.azure.domain.AzureDevOpsPRDTO;
import com.bemacro.integration.azure.domain.AzureReviewerDTO;
import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Handler for fetching Pull Requests from Azure DevOps API.
 * Uses minTime parameter for efficient incremental sync.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component("azurePullRequestHandler")
@RequiredArgsConstructor
public class PullRequestHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch pull requests with minTime incremental sync.
     */
    public List<AzureDevOpsPRDTO> fetchPullRequests(String organization, String project, 
                                                      String repositoryId, String pat,
                                                      Instant lastSyncAt) {
        List<AzureDevOpsPRDTO> pullRequests = new ArrayList<>();
        
        StringBuilder urlBuilder = new StringBuilder(
            AzureDevOpsEndpoint.PULL_REQUESTS.toUrl(null, organization, project, repositoryId)
        );
        urlBuilder.append("?api-version=7.1&$top=100&searchCriteria.status=all");
        
        // Incremental sync: Azure DevOps supports minTime
        if (lastSyncAt != null) {
            String minTime = DateTimeFormatter.ISO_INSTANT.format(lastSyncAt);
            urlBuilder.append("&searchCriteria.minTime=").append(minTime);
        }
        
        log.info("Fetching Azure DevOps PRs: org={}, project={}, repo={}", 
                organization, project, repositoryId);
        
        HttpHeaders headers = createAuthHeaders(pat);
        
        String url = urlBuilder.toString();
        int skip = 0;
        boolean hasMore = true;
        
        while (hasMore) {
            String pagedUrl = url + "&$skip=" + skip;
            log.debug("Fetching with skip={}", skip);
            
            try {
                String response = httpClient.get(pagedUrl, headers);
                JsonNode responseNode = jsonParser.parse(response);
                
                JsonNode valuesNode = responseNode.get("value");
                if (valuesNode == null || !valuesNode.isArray() || valuesNode.isEmpty()) {
                    hasMore = false;
                    continue;
                }
                
                for (JsonNode prNode : valuesNode) {
                    pullRequests.add(parsePullRequest(prNode));
                }
                
                if (valuesNode.size() < 100) {
                    hasMore = false;
                } else {
                    skip += 100;
                }
                
            } catch (Exception e) {
                log.error("Failed to fetch Azure DevOps PRs", e);
                hasMore = false;
            }
        }
        
        log.info("Fetched {} Azure DevOps pull requests", pullRequests.size());
        return pullRequests;
    }

    /**
     * Fetch reviewers for a pull request.
     */
    public List<AzureReviewerDTO> fetchReviewers(String organization, String project,
                                                   int pullRequestId, String pat) {
        List<AzureReviewerDTO> reviewers = new ArrayList<>();
        
        String url = AzureDevOpsEndpoint.PULL_REQUEST_REVIEWERS.toUrl(
                null, organization, project, pullRequestId) + "?api-version=7.1";
        HttpHeaders headers = createAuthHeaders(pat);
        
        try {
            String response = httpClient.get(url, headers);
            JsonNode responseNode = jsonParser.parse(response);
            
            JsonNode valuesNode = responseNode.get("value");
            if (valuesNode != null && valuesNode.isArray()) {
                for (JsonNode reviewerNode : valuesNode) {
                    reviewers.add(parseReviewer(reviewerNode));
                }
            }
            
        } catch (Exception e) {
            log.error("Failed to fetch reviewers for PR {}", pullRequestId, e);
        }
        
        return reviewers;
    }

    private AzureDevOpsPRDTO parsePullRequest(JsonNode node) {
        AzureDevOpsPRDTO pr = AzureDevOpsPRDTO.builder()
                .pullRequestId(node.get("pullRequestId").asInt())
                .title(jsonParser.getString(node, "title"))
                .description(jsonParser.getString(node, "description"))
                .status(jsonParser.getString(node, "status"))
                .isDraft(node.has("isDraft") && node.get("isDraft").asBoolean())
                .sourceRefName(jsonParser.getString(node, "sourceRefName"))
                .targetRefName(jsonParser.getString(node, "targetRefName"))
                .mergeStatus(jsonParser.getString(node, "mergeStatus"))
                .lastMergeCommitId(jsonParser.getString(node, "lastMergeCommit", "commitId"))
                .build();
        
        // Author (createdBy)
        if (node.has("createdBy") && !node.get("createdBy").isNull()) {
            JsonNode createdBy = node.get("createdBy");
            pr.setCreatedByDisplayName(jsonParser.getString(createdBy, "displayName"));
            pr.setCreatedByEmail(jsonParser.getString(createdBy, "uniqueName"));
            pr.setCreatedById(jsonParser.getString(createdBy, "id"));
        }
        
        // Timestamps
        pr.setCreationDate(parseTimestamp(jsonParser.getString(node, "creationDate")));
        pr.setClosedDate(parseTimestamp(jsonParser.getString(node, "closedDate")));
        
        // Detect revert
        pr.setRevert(pr.detectRevert());
        
        // Web URL
        if (node.has("url")) {
            String apiUrl = node.get("url").asText();
            // Convert API URL to web URL
            pr.setWebUrl(apiUrl.replace("/_apis/git/pullRequests/", "/_git/repository/pullrequest/"));
        }
        
        return pr;
    }

    private AzureReviewerDTO parseReviewer(JsonNode node) {
        return AzureReviewerDTO.builder()
                .id(jsonParser.getString(node, "id"))
                .displayName(jsonParser.getString(node, "displayName"))
                .uniqueName(jsonParser.getString(node, "uniqueName"))
                .vote(node.has("vote") ? node.get("vote").asInt() : 0)
                .isRequired(node.has("isRequired") && node.get("isRequired").asBoolean())
                .hasDeclined(node.has("hasDeclined") && node.get("hasDeclined").asBoolean())
                .build();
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

    private HttpHeaders createAuthHeaders(String pat) {
        String auth = ":" + pat;
        byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Basic " + new String(encodedAuth));
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
