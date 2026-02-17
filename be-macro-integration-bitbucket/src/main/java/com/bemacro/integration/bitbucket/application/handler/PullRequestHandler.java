package com.bemacro.integration.bitbucket.application.handler;

import com.bemacro.integration.bitbucket.domain.BitbucketEndpoint;
import com.bemacro.integration.bitbucket.domain.BitbucketPRDTO;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Handler for fetching Pull Requests from Bitbucket API.
 * Note: Bitbucket doesn't support date filtering, so we fetch all and filter client-side.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component("bitbucketPullRequestHandler")
@RequiredArgsConstructor
public class PullRequestHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch pull requests.
     * Note: Bitbucket API doesn't support date range filtering.
     * We fetch all and filter client-side by updatedOn.
     */
    public List<BitbucketPRDTO> fetchPullRequests(String workspace, String repoSlug,
                                                    Map<String, String> credentials,
                                                    Instant lastSyncAt) {
        List<BitbucketPRDTO> pullRequests = new ArrayList<>();
        
        String baseUrl = BitbucketEndpoint.PULL_REQUESTS.toUrl(null, workspace, repoSlug);
        String url = baseUrl + "?state=OPEN&state=MERGED&state=DECLINED&pagelen=50";
        
        log.info("Fetching Bitbucket PRs: workspace={}, repo={}", workspace, repoSlug);
        
        HttpHeaders headers = createAuthHeaders(credentials);
        
        String nextUrl = url;
        boolean continuesFetching = true;
        
        while (nextUrl != null && continuesFetching) {
            try {
                String response = httpClient.get(nextUrl, headers);
                JsonNode responseNode = jsonParser.parse(response);
                
                JsonNode valuesNode = responseNode.get("values");
                if (valuesNode == null || !valuesNode.isArray()) {
                    break;
                }
                
                for (JsonNode prNode : valuesNode) {
                    BitbucketPRDTO pr = parsePullRequest(prNode);
                    
                    // Client-side incremental filter
                    if (lastSyncAt != null && pr.getUpdatedOn() != null) {
                        if (pr.getUpdatedOn().isBefore(lastSyncAt)) {
                            // Old PR, but Bitbucket doesn't guarantee order - continue checking
                            continue;
                        }
                    }
                    
                    pullRequests.add(pr);
                }
                
                // Get next page
                if (responseNode.has("next")) {
                    nextUrl = responseNode.get("next").asText();
                } else {
                    nextUrl = null;
                }
                
            } catch (Exception e) {
                log.error("Failed to fetch Bitbucket PRs", e);
                nextUrl = null;
            }
        }
        
        log.info("Fetched {} Bitbucket pull requests", pullRequests.size());
        return pullRequests;
    }

    private BitbucketPRDTO parsePullRequest(JsonNode node) {
        BitbucketPRDTO pr = BitbucketPRDTO.builder()
                .id(node.get("id").asLong())
                .title(jsonParser.getString(node, "title"))
                .description(jsonParser.getString(node, "description"))
                .state(jsonParser.getString(node, "state"))
                .build();
        
        // Author
        if (node.has("author") && !node.get("author").isNull()) {
            JsonNode author = node.get("author");
            pr.setAuthorDisplayName(jsonParser.getString(author, "display_name"));
            pr.setAuthorAccountId(jsonParser.getString(author, "account_id"));
            if (author.has("nickname")) {
                pr.setAuthorUsername(jsonParser.getString(author, "nickname"));
            }
        }
        
        // Branches
        if (node.has("source") && !node.get("source").isNull()) {
            JsonNode source = node.get("source");
            if (source.has("branch")) {
                pr.setSourceBranch(jsonParser.getString(source.get("branch"), "name"));
            }
            if (source.has("repository") && !source.get("repository").isNull()) {
                pr.setSourceRepoFullName(jsonParser.getString(source.get("repository"), "full_name"));
            }
        }
        if (node.has("destination") && !node.get("destination").isNull()) {
            JsonNode dest = node.get("destination");
            if (dest.has("branch")) {
                pr.setTargetBranch(jsonParser.getString(dest.get("branch"), "name"));
            }
            if (dest.has("repository") && !dest.get("repository").isNull()) {
                pr.setTargetRepoFullName(jsonParser.getString(dest.get("repository"), "full_name"));
            }
        }
        
        // Timestamps
        pr.setCreatedOn(parseTimestamp(jsonParser.getString(node, "created_on")));
        pr.setUpdatedOn(parseTimestamp(jsonParser.getString(node, "updated_on")));
        
        // Web URL
        if (node.has("links") && node.get("links").has("html")) {
            pr.setWebUrl(jsonParser.getString(node.get("links").get("html"), "href"));
        }
        
        // Comment count
        if (node.has("comment_count")) {
            pr.setCommentCount(node.get("comment_count").asInt());
        }
        if (node.has("task_count")) {
            pr.setTaskCount(node.get("task_count").asInt());
        }
        
        // Detect revert
        pr.setRevert(pr.detectRevert());
        
        return pr;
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

    private HttpHeaders createAuthHeaders(Map<String, String> credentials) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Prefer API token (Bearer auth)
        String apiToken = credentials.get("token");
        if (apiToken != null && !apiToken.isBlank()) {
            headers.setBearerAuth(apiToken);
            return headers;
        }

        // Fallback to app password (Basic auth)
        String username = credentials.get("username");
        String appPassword = credentials.get("appPassword");
        if (username != null && appPassword != null) {
            String auth = username + ":" + appPassword;
            byte[] encodedAuth = java.util.Base64.getEncoder().encode(auth.getBytes());
            headers.set("Authorization", "Basic " + new String(encodedAuth));
        }

        return headers;
    }
}
