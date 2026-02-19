package com.bemacro.integration.github.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.ReviewState;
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

    private static final int PR_PAGE_SIZE = 100;

    /**
     * List pull requests for be-macro-git sync. Returns core PullRequestResponse with
     * commitShas, reviews, mergedBy, hasConflicts filled. Pagination is handled internally.
     */
    public List<PullRequestResponse> listPullRequests(String token, String owner, String repo, String state) {
        List<PullRequestResponse> result = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);
        String prState = (state != null && !state.isBlank()) ? state : "all";
        String baseUrl = GitHubEndpoint.PULL_REQUESTS.toUrl(null, owner, repo)
                + "?state=" + prState + "&per_page=" + PR_PAGE_SIZE + "&sort=updated&direction=desc";

        int page = 1;
        int maxPages = 200;

        while (page <= maxPages) {
            try {
                String url = baseUrl + "&page=" + page;
                String response = httpClient.get(url, headers);
                JsonNode prArray = jsonParser.parse(response);

                if (!prArray.isArray() || prArray.isEmpty()) {
                    break;
                }

                for (JsonNode prNode : prArray) {
                    PullRequestResponse pr = toPullRequestResponse(prNode, token, owner, repo);
                    result.add(pr);
                }

                if (prArray.size() < PR_PAGE_SIZE) {
                    break;
                }
                page++;
            } catch (Exception e) {
                log.error("Failed to fetch PRs page {} for {}/{}", page, owner, repo, e);
                break;
            }
        }

        log.info("Fetched {} pull requests for {}/{}", result.size(), owner, repo);
        return result;
    }

    private PullRequestResponse toPullRequestResponse(JsonNode prNode, String token, String owner, String repo) {
        JsonNode user = prNode.get("user");
        JsonNode head = prNode.get("head");
        JsonNode base = prNode.get("base");

        String stateStr = jsonParser.getString(prNode, "state");
        boolean merged = prNode.has("merged_at") && !prNode.get("merged_at").isNull();
        boolean draft = prNode.has("draft") && prNode.get("draft").asBoolean();
        PullRequestState prState;
        if (draft) {
            prState = PullRequestState.DRAFT;
        } else if (merged) {
            prState = PullRequestState.MERGED;
        } else if ("open".equalsIgnoreCase(stateStr)) {
            prState = PullRequestState.OPEN;
        } else {
            prState = PullRequestState.CLOSED;
        }

        int number = prNode.get("number").asInt();
        List<String> commitShas = fetchPrCommitShas(token, owner, repo, number);
        List<PullRequestResponse.ReviewResponse> reviews = fetchReviewResponses(token, owner, repo, number);
        String mergedBy = prNode.has("merged_by") && !prNode.get("merged_by").isNull()
                ? jsonParser.getString(prNode.get("merged_by"), "login")
                : null;
        String mergeCommitSha = jsonParser.getString(prNode, "merge_commit_sha");
        String mergeableState = jsonParser.getString(prNode, "mergeable_state");
        Boolean hasConflicts = "dirty".equalsIgnoreCase(mergeableState);

        return PullRequestResponse.builder()
                .externalId(String.valueOf(prNode.get("id").asLong()))
                .number(number)
                .title(jsonParser.getString(prNode, "title"))
                .description(jsonParser.getString(prNode, "body"))
                .authorName(user != null ? jsonParser.getString(user, "login") : null)
                .authorEmail(null)
                .authorUsername(user != null ? jsonParser.getString(user, "login") : null)
                .sourceBranch(head != null ? jsonParser.getString(head, "ref") : null)
                .targetBranch(base != null ? jsonParser.getString(base, "ref") : null)
                .state(prState)
                .isDraft(draft)
                .createdAt(parseTimestamp(jsonParser.getString(prNode, "created_at")))
                .updatedAt(parseTimestamp(jsonParser.getString(prNode, "updated_at")))
                .mergedAt(parseTimestamp(jsonParser.getString(prNode, "merged_at")))
                .closedAt(parseTimestamp(jsonParser.getString(prNode, "closed_at")))
                .mergedBy(mergedBy)
                .mergeCommitSha(mergeCommitSha)
                .webUrl(jsonParser.getString(prNode, "html_url"))
                .additions(prNode.has("additions") ? prNode.get("additions").asInt() : 0)
                .deletions(prNode.has("deletions") ? prNode.get("deletions").asInt() : 0)
                .filesChanged(prNode.has("changed_files") ? prNode.get("changed_files").asInt() : 0)
                .commitsCount(commitShas.size())
                .commentsCount(prNode.has("comments") ? prNode.get("comments").asInt() : 0)
                .reviewCommentsCount(prNode.has("review_comments") ? prNode.get("review_comments").asInt() : 0)
                .commitShas(commitShas)
                .reviews(reviews)
                .hasConflicts(hasConflicts)
                .build();
    }

    private List<String> fetchPrCommitShas(String token, String owner, String repo, int prNumber) {
        List<String> shas = new ArrayList<>();
        String url = GitHubEndpoint.PULL_REQUEST_COMMITS.toUrl(null, owner, repo, prNumber) + "?per_page=100";
        HttpHeaders headers = createAuthHeaders(token);
        try {
            String response = httpClient.get(url, headers);
            JsonNode arr = jsonParser.parse(response);
            if (arr.isArray()) {
                for (JsonNode node : arr) {
                    if (node.has("sha")) {
                        shas.add(node.get("sha").asText());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch commits for PR #{}/{}: {}", prNumber, owner + "/" + repo, e.getMessage());
        }
        return shas;
    }

    private List<PullRequestResponse.ReviewResponse> fetchReviewResponses(String token, String owner, String repo, int prNumber) {
        List<PullRequestResponse.ReviewResponse> list = new ArrayList<>();
        String url = GitHubEndpoint.PULL_REQUEST_REVIEWS.toUrl(null, owner, repo, prNumber);
        HttpHeaders headers = createAuthHeaders(token);
        try {
            String response = httpClient.get(url, headers);
            JsonNode arr = jsonParser.parse(response);
            if (arr.isArray()) {
                for (JsonNode node : arr) {
                    JsonNode u = node.get("user");
                    String stateStr = jsonParser.getString(node, "state");
                    list.add(PullRequestResponse.ReviewResponse.builder()
                            .reviewerName(u != null ? jsonParser.getString(u, "login") : null)
                            .reviewerEmail(null)
                            .reviewerUsername(u != null ? jsonParser.getString(u, "login") : null)
                            .state(toCoreReviewState(stateStr))
                            .submittedAt(parseTimestamp(jsonParser.getString(node, "submitted_at")))
                            .body(jsonParser.getString(node, "body"))
                            .build());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch reviews for PR #{}/{}: {}", prNumber, owner + "/" + repo, e.getMessage());
        }
        return list;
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

    private static com.bemacro.integration.core.presentation.model.ReviewState toCoreReviewState(String state) {
        if (state == null || state.isBlank())
            return com.bemacro.integration.core.presentation.model.ReviewState.PENDING;
        return switch (state.toUpperCase()) {
            case "APPROVED" -> com.bemacro.integration.core.presentation.model.ReviewState.APPROVED;
            case "CHANGES_REQUESTED" -> com.bemacro.integration.core.presentation.model.ReviewState.CHANGES_REQUESTED;
            case "COMMENTED" -> com.bemacro.integration.core.presentation.model.ReviewState.COMMENTED;
            case "DISMISSED" -> com.bemacro.integration.core.presentation.model.ReviewState.DISMISSED;
            default -> com.bemacro.integration.core.presentation.model.ReviewState.PENDING;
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
