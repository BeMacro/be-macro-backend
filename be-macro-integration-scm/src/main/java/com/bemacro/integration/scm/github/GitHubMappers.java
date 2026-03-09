package com.bemacro.integration.scm.github;

import com.bemacro.integration.core.infrastructure.engine.FetchContext;
import com.bemacro.integration.core.infrastructure.parser.IntegrationParseUtils;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.ReviewState;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;

import java.util.ArrayList;
import java.util.List;

public final class GitHubMappers {

    private GitHubMappers() {
    }

    public static RepositoryResponse toRepository(JsonNode node, JsonResponseParser jsonParser) {
        return RepositoryResponse.builder()
                .id(String.valueOf(node.get("id").asLong()))
                .name(node.get("name").asText())
                .fullName(node.get("full_name").asText())
                .description(jsonParser.getString(node, "description"))
                .isPrivate(node.get("private").asBoolean())
                .defaultBranch(jsonParser.getString(node, "default_branch"))
                .cloneUrl(jsonParser.getString(node, "clone_url"))
                .build();
    }

    public static PullRequestResponse toPullRequest(JsonNode prNode, FetchContext ctx,
                                                     String owner, String repo) {
        JsonResponseParser jsonParser = ctx.jsonParser();
        JsonNode user = prNode.get("user");
        JsonNode head = prNode.get("head");
        JsonNode base = prNode.get("base");

        boolean merged = prNode.has("merged_at") && !prNode.get("merged_at").isNull();
        boolean draft = prNode.has("draft") && prNode.get("draft").asBoolean();
        PullRequestState prState;
        if (draft) {
            prState = PullRequestState.DRAFT;
        } else if (merged) {
            prState = PullRequestState.MERGED;
        } else if ("open".equalsIgnoreCase(jsonParser.getString(prNode, "state"))) {
            prState = PullRequestState.OPEN;
        } else {
            prState = PullRequestState.CLOSED;
        }

        int number = prNode.get("number").asInt();

        List<String> commitShas = ctx.enrichmentExecutor().fetchSoftly(
                "github-pr-commits",
                () -> fetchPrCommitShas(ctx, owner, repo, number),
                List.of());

        List<PullRequestResponse.ReviewResponse> reviews = ctx.enrichmentExecutor().fetchSoftly(
                "github-pr-reviews",
                () -> fetchReviewResponses(ctx, owner, repo, number),
                List.of());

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
                .createdAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(prNode, "created_at")))
                .updatedAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(prNode, "updated_at")))
                .mergedAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(prNode, "merged_at")))
                .closedAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(prNode, "closed_at")))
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

    public static OrganizationResponse toOrganization(JsonNode node, JsonResponseParser jsonParser) {
        return OrganizationResponse.builder()
                .id(node.get("login").asText())
                .name(node.get("login").asText())
                .avatarUrl(jsonParser.getString(node, "avatar_url"))
                .repositoryCount(0)
                .build();
    }

    public static ReviewState toCoreReviewState(String state) {
        if (state == null || state.isBlank()) {
            return ReviewState.PENDING;
        }
        return switch (state.toUpperCase()) {
            case "APPROVED" -> ReviewState.APPROVED;
            case "CHANGES_REQUESTED" -> ReviewState.CHANGES_REQUESTED;
            case "COMMENTED" -> ReviewState.COMMENTED;
            case "DISMISSED" -> ReviewState.DISMISSED;
            default -> ReviewState.PENDING;
        };
    }

    // ==================== Enrichment Helpers ====================

    private static List<String> fetchPrCommitShas(FetchContext ctx, String owner, String repo, int number) {
        List<String> shas = new ArrayList<>();
        String url = GitHubEndpoint.PULL_REQUEST_COMMITS.toUrl(null, owner, repo, number) + "?per_page=100";
        HttpHeaders headers = GitHubPolicies.githubHeaders(ctx.token());
        String response = ctx.httpClient().get(url, headers);
        JsonNode arr = ctx.jsonParser().parse(response);
        if (arr.isArray()) {
            for (JsonNode node : arr) {
                if (node.has("sha")) {
                    shas.add(node.get("sha").asText());
                }
            }
        }
        return shas;
    }

    private static List<PullRequestResponse.ReviewResponse> fetchReviewResponses(FetchContext ctx,
                                                                                  String owner, String repo,
                                                                                  int number) {
        List<PullRequestResponse.ReviewResponse> list = new ArrayList<>();
        String url = GitHubEndpoint.PULL_REQUEST_REVIEWS.toUrl(null, owner, repo, number);
        HttpHeaders headers = GitHubPolicies.githubHeaders(ctx.token());
        String response = ctx.httpClient().get(url, headers);
        JsonNode arr = ctx.jsonParser().parse(response);
        if (arr.isArray()) {
            for (JsonNode node : arr) {
                JsonNode u = node.get("user");
                String stateStr = ctx.jsonParser().getString(node, "state");
                list.add(PullRequestResponse.ReviewResponse.builder()
                        .reviewerName(u != null ? ctx.jsonParser().getString(u, "login") : null)
                        .reviewerEmail(null)
                        .reviewerUsername(u != null ? ctx.jsonParser().getString(u, "login") : null)
                        .state(toCoreReviewState(stateStr))
                        .submittedAt(IntegrationParseUtils.parseTimestamp(ctx.jsonParser().getString(node, "submitted_at")))
                        .body(ctx.jsonParser().getString(node, "body"))
                        .build());
            }
        }
        return list;
    }
}
