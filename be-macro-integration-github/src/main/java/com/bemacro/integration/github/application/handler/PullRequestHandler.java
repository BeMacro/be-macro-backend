package com.bemacro.integration.github.application.handler;

import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.github.domain.*;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Handler for fetching Pull Requests from GitHub API.
 * Implements incremental sync by sorting by updated_at and stopping at last
 * sync.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component("githubPullRequestHandler")
@RequiredArgsConstructor
public class PullRequestHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Fetch pull requests with incremental sync support.
     * Sorted by updated_at descending, stops when reaching lastSyncAt.
     */
    public List<PullRequestDTO> fetchPullRequests(FetchPullRequestsRequest request) {
        List<PullRequestDTO> pullRequests = new ArrayList<>();

        String baseUrl = GitHubEndpoint.PULL_REQUESTS.toUrl(null, request.getOwner(), request.getRepo());
        String url = baseUrl + "?state=" + request.getState()
                + "&sort=updated&direction=desc"
                + "&per_page=" + request.getPerPage();

        log.info("Fetching PRs: owner={}, repo={}, lastSyncAt={}",
                request.getOwner(), request.getRepo(), request.getLastSyncAt());

        HttpHeaders headers = createAuthHeaders(request.getToken());

        int page = 1;
        boolean hasMore = true;

        while (hasMore) {
            String pagedUrl = url + "&page=" + page;
            log.debug("Fetching page {}: {}", page, pagedUrl);

            try {
                String response = httpClient.get(pagedUrl, headers);
                JsonNode prArray = jsonParser.parse(response);

                if (!prArray.isArray() || prArray.isEmpty()) {
                    hasMore = false;
                    continue;
                }

                for (JsonNode prNode : prArray) {
                    PullRequestDTO pr = parsePullRequest(prNode);

                    // Incremental sync: stop if PR is older than lastSyncAt
                    if (request.getLastSyncAt() != null && pr.getUpdatedAt() != null) {
                        if (pr.getUpdatedAt().isBefore(request.getLastSyncAt())) {
                            log.info("Reached lastSyncAt, stopping. Fetched {} PRs", pullRequests.size());
                            hasMore = false;
                            break;
                        }
                    }

                    pullRequests.add(pr);
                }

                // Check if there might be more pages
                if (prArray.size() < request.getPerPage()) {
                    hasMore = false;
                } else {
                    page++;
                }

            } catch (Exception e) {
                log.error("Failed to fetch PRs page {}", page, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} pull requests", pullRequests.size());
        return pullRequests;
    }

    /**
     * Fetch detailed PR info including stats.
     */
    public PullRequestDTO fetchPullRequestDetail(String owner, String repo, int number, String token) {
        String url = GitHubEndpoint.PULL_REQUEST.toUrl(null, owner, repo, number);
        HttpHeaders headers = createAuthHeaders(token);

        try {
            String response = httpClient.get(url, headers);
            JsonNode prNode = jsonParser.parse(response);
            PullRequestDTO pr = parsePullRequest(prNode);

            // Detail endpoint includes stats
            pr.setAdditions(jsonParser.getInt(prNode, "additions", 0));
            pr.setDeletions(jsonParser.getInt(prNode, "deletions", 0));
            pr.setChangedFilesCount(jsonParser.getInt(prNode, "changed_files", 0));

            if (prNode.has("merged_by") && !prNode.get("merged_by").isNull()) {
                pr.setMergedBy(jsonParser.getString(prNode.get("merged_by"), "login"));
            }

            pr.setMergeCommitSha(jsonParser.getString(prNode, "merge_commit_sha"));

            return pr;

        } catch (Exception e) {
            log.error("Failed to fetch PR detail: {}/{}/{}", owner, repo, number, e);
            return null;
        }
    }

    /**
     * Fetch reviews for a pull request.
     */
    public List<PRReviewDTO> fetchReviews(String owner, String repo, int number, String token) {
        List<PRReviewDTO> reviews = new ArrayList<>();
        String url = GitHubEndpoint.PULL_REQUEST_REVIEWS.toUrl(null, owner, repo, number);
        HttpHeaders headers = createAuthHeaders(token);

        try {
            String response = httpClient.get(url, headers);
            JsonNode reviewArray = jsonParser.parse(response);

            for (JsonNode reviewNode : reviewArray) {
                reviews.add(parseReview(reviewNode));
            }

        } catch (Exception e) {
            log.error("Failed to fetch reviews for PR {}", number, e);
        }

        return reviews;
    }

    /**
     * Parse PR JSON to DTO.
     */
    private PullRequestDTO parsePullRequest(JsonNode node) {
        PullRequestDTO pr = PullRequestDTO.builder()
                .externalId(node.get("id").asLong())
                .number(node.get("number").asInt())
                .title(jsonParser.getString(node, "title"))
                .body(jsonParser.getString(node, "body"))
                .webUrl(jsonParser.getString(node, "html_url"))
                .draft(node.has("draft") && node.get("draft").asBoolean())
                .build();

        // Author
        if (node.has("user") && !node.get("user").isNull()) {
            pr.setAuthorLogin(jsonParser.getString(node.get("user"), "login"));
        }

        // Branches
        if (node.has("head") && !node.get("head").isNull()) {
            pr.setSourceBranch(jsonParser.getString(node.get("head"), "ref"));
            if (node.get("head").has("repo") && !node.get("head").get("repo").isNull()) {
                pr.setSourceRepoFullName(jsonParser.getString(node.get("head").get("repo"), "full_name"));
            }
        }
        if (node.has("base") && !node.get("base").isNull()) {
            pr.setTargetBranch(jsonParser.getString(node.get("base"), "ref"));
            if (node.get("base").has("repo") && !node.get("base").get("repo").isNull()) {
                pr.setTargetRepoFullName(jsonParser.getString(node.get("base").get("repo"), "full_name"));
            }
        }

        // State
        pr.setState(parseState(node));

        // Timestamps
        pr.setCreatedAt(parseTimestamp(jsonParser.getString(node, "created_at")));
        pr.setUpdatedAt(parseTimestamp(jsonParser.getString(node, "updated_at")));
        pr.setMergedAt(parseTimestamp(jsonParser.getString(node, "merged_at")));
        pr.setClosedAt(parseTimestamp(jsonParser.getString(node, "closed_at")));

        // Detect revert
        pr.setRevert(pr.detectRevert());

        return pr;
    }

    /**
     * Parse review JSON to DTO.
     */
    private PRReviewDTO parseReview(JsonNode node) {
        PRReviewDTO review = PRReviewDTO.builder()
                .externalId(node.get("id").asLong())
                .state(parseReviewState(jsonParser.getString(node, "state")))
                .body(jsonParser.getString(node, "body"))
                .submittedAt(parseTimestamp(jsonParser.getString(node, "submitted_at")))
                .commitId(jsonParser.getString(node, "commit_id"))
                .build();

        if (node.has("user") && !node.get("user").isNull()) {
            review.setReviewerLogin(jsonParser.getString(node.get("user"), "login"));
        }

        return review;
    }

    private PRState parseState(JsonNode node) {
        String state = jsonParser.getString(node, "state");
        boolean merged = node.has("merged_at") && !node.get("merged_at").isNull();

        if (merged)
            return PRState.MERGED;
        if ("closed".equalsIgnoreCase(state))
            return PRState.CLOSED;
        return PRState.OPEN;
    }

    private ReviewState parseReviewState(String state) {
        if (state == null)
            return ReviewState.PENDING;
        return switch (state.toUpperCase()) {
            case "APPROVED" -> ReviewState.APPROVED;
            case "CHANGES_REQUESTED" -> ReviewState.CHANGES_REQUESTED;
            case "COMMENTED" -> ReviewState.COMMENTED;
            case "DISMISSED" -> ReviewState.DISMISSED;
            default -> ReviewState.PENDING;
        };
    }

    private Instant parseTimestamp(String timestamp) {
        if (timestamp == null || timestamp.isBlank())
            return null;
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
