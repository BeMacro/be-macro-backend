package com.bemacro.integration.gitlab.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.gitlab.domain.GitLabEndpoint;
import com.bemacro.integration.gitlab.domain.MRState;
import com.bemacro.integration.gitlab.domain.MergeRequestDTO;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Handler for fetching Merge Requests from GitLab API.
 * Uses updated_after parameter for efficient incremental sync.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component("gitlabMergeRequestHandler")
@RequiredArgsConstructor
public class MergeRequestHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch merge requests with incremental sync using updated_after.
     */
    public List<MergeRequestDTO> fetchMergeRequests(String projectId, String token, 
                                                      Instant lastSyncAt, String baseUrl) {
        List<MergeRequestDTO> mergeRequests = new ArrayList<>();
        
        StringBuilder urlBuilder = new StringBuilder(GitLabEndpoint.MERGE_REQUESTS.toUrl(baseUrl, projectId));
        urlBuilder.append("?state=all&with_stats=true&per_page=100&order_by=updated_at&sort=desc");
        
        // Incremental sync: GitLab supports updated_after directly
        if (lastSyncAt != null) {
            urlBuilder.append("&updated_after=").append(lastSyncAt.toString());
        }
        
        log.info("Fetching MRs: projectId={}, lastSyncAt={}", projectId, lastSyncAt);
        
        HttpHeaders headers = createAuthHeaders(token);
        
        int page = 1;
        boolean hasMore = true;
        
        while (hasMore) {
            String pagedUrl = urlBuilder + "&page=" + page;
            log.debug("Fetching page {}", page);
            
            try {
                String response = httpClient.get(pagedUrl, headers);
                JsonNode mrArray = jsonParser.parse(response);
                
                if (!mrArray.isArray() || mrArray.isEmpty()) {
                    hasMore = false;
                    continue;
                }
                
                for (JsonNode mrNode : mrArray) {
                    mergeRequests.add(parseMergeRequest(mrNode));
                }
                
                if (mrArray.size() < 100) {
                    hasMore = false;
                } else {
                    page++;
                }
                
            } catch (Exception e) {
                log.error("Failed to fetch MRs page {}", page, e);
                hasMore = false;
            }
        }
        
        log.info("Fetched {} merge requests", mergeRequests.size());
        return mergeRequests;
    }

    /**
     * Fetch approvals for a merge request.
     */
    public void fetchApprovals(MergeRequestDTO mr, String projectId, String token, String baseUrl) {
        String url = GitLabEndpoint.MERGE_REQUEST_APPROVALS.toUrl(baseUrl, projectId, mr.getIid());
        HttpHeaders headers = createAuthHeaders(token);
        
        try {
            String response = httpClient.get(url, headers);
            JsonNode approvalsNode = jsonParser.parse(response);
            
            mr.setApproved(approvalsNode.has("approved") && approvalsNode.get("approved").asBoolean());
            mr.setApprovalsRequired(jsonParser.getInt(approvalsNode, "approvals_required", 0));
            mr.setApprovalsLeft(jsonParser.getInt(approvalsNode, "approvals_left", 0));
            
            if (approvalsNode.has("approved_by") && approvalsNode.get("approved_by").isArray()) {
                List<String> approvers = new ArrayList<>();
                for (JsonNode approver : approvalsNode.get("approved_by")) {
                    if (approver.has("user")) {
                        approvers.add(jsonParser.getString(approver.get("user"), "username"));
                    }
                }
                mr.setApprovedBy(approvers);
            }
            
        } catch (Exception e) {
            log.error("Failed to fetch approvals for MR {}", mr.getIid(), e);
        }
    }

    private MergeRequestDTO parseMergeRequest(JsonNode node) {
        MergeRequestDTO mr = MergeRequestDTO.builder()
                .id(node.get("id").asLong())
                .iid(node.get("iid").asInt())
                .title(jsonParser.getString(node, "title"))
                .description(jsonParser.getString(node, "description"))
                .sourceBranch(jsonParser.getString(node, "source_branch"))
                .targetBranch(jsonParser.getString(node, "target_branch"))
                .webUrl(jsonParser.getString(node, "web_url"))
                .draft(node.has("draft") && node.get("draft").asBoolean())
                .workInProgress(node.has("work_in_progress") && node.get("work_in_progress").asBoolean())
                .build();
        
        // Author
        if (node.has("author") && !node.get("author").isNull()) {
            mr.setAuthorUsername(jsonParser.getString(node.get("author"), "username"));
        }
        
        // Merged by
        if (node.has("merged_by") && !node.get("merged_by").isNull()) {
            mr.setMergedBy(jsonParser.getString(node.get("merged_by"), "username"));
        }
        
        // State
        mr.setState(parseState(jsonParser.getString(node, "state")));
        
        // Timestamps
        mr.setCreatedAt(parseTimestamp(jsonParser.getString(node, "created_at")));
        mr.setUpdatedAt(parseTimestamp(jsonParser.getString(node, "updated_at")));
        mr.setMergedAt(parseTimestamp(jsonParser.getString(node, "merged_at")));
        mr.setClosedAt(parseTimestamp(jsonParser.getString(node, "closed_at")));
        
        // Stats from with_stats=true
        if (node.has("changes_count")) {
            mr.setChangesCount(node.get("changes_count").asInt());
        }
        
        mr.setMergeCommitSha(jsonParser.getString(node, "merge_commit_sha"));
        
        // Detect revert
        mr.setRevert(mr.detectRevert());
        
        return mr;
    }

    private MRState parseState(String state) {
        if (state == null) return MRState.OPENED;
        return switch (state.toLowerCase()) {
            case "merged" -> MRState.MERGED;
            case "closed" -> MRState.CLOSED;
            case "locked" -> MRState.LOCKED;
            default -> MRState.OPENED;
        };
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
