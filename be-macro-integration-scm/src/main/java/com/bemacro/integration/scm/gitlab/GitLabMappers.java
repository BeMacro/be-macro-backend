package com.bemacro.integration.scm.gitlab;

import com.bemacro.integration.core.infrastructure.engine.FetchContext;
import com.bemacro.integration.core.infrastructure.parser.IntegrationParseUtils;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.ReviewState;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

public final class GitLabMappers {

    private GitLabMappers() {
    }

    public static RepositoryResponse toRepository(JsonNode node, JsonResponseParser jsonParser) {
        return RepositoryResponse.builder()
                .id(String.valueOf(node.get("id").asLong()))
                .name(node.get("path_with_namespace").asText())
                .fullName(node.get("path_with_namespace").asText())
                .description(jsonParser.getString(node, "description"))
                .isPrivate("private".equals(jsonParser.getString(node, "visibility")))
                .defaultBranch(jsonParser.getString(node, "default_branch"))
                .cloneUrl(jsonParser.getString(node, "http_url_to_repo"))
                .build();
    }

    public static PullRequestResponse toMergeRequest(JsonNode node, FetchContext ctx) {
        JsonResponseParser jsonParser = ctx.jsonParser();

        String stateStr = jsonParser.getString(node, "state");
        boolean draft = (node.has("draft") && node.get("draft").asBoolean())
                || (node.has("work_in_progress") && node.get("work_in_progress").asBoolean());

        PullRequestState prState;
        if (draft) {
            prState = PullRequestState.DRAFT;
        } else {
            prState = mapMergeRequestState(stateStr);
        }

        String authorUsername = null;
        if (node.has("author") && !node.get("author").isNull()) {
            authorUsername = jsonParser.getString(node.get("author"), "username");
        }

        String mergedBy = null;
        if (node.has("merged_by") && !node.get("merged_by").isNull()) {
            mergedBy = jsonParser.getString(node.get("merged_by"), "username");
        }

        List<String> commitShas = new ArrayList<>();
        // GitLab MR list does not return commit SHAs directly

        return PullRequestResponse.builder()
                .externalId(String.valueOf(node.get("id").asLong()))
                .number(node.get("iid").asInt())
                .title(jsonParser.getString(node, "title"))
                .description(jsonParser.getString(node, "description"))
                .authorUsername(authorUsername)
                .sourceBranch(jsonParser.getString(node, "source_branch"))
                .targetBranch(jsonParser.getString(node, "target_branch"))
                .state(prState)
                .isDraft(draft)
                .createdAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(node, "created_at")))
                .updatedAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(node, "updated_at")))
                .mergedAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(node, "merged_at")))
                .closedAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(node, "closed_at")))
                .mergedBy(mergedBy)
                .mergeCommitSha(jsonParser.getString(node, "merge_commit_sha"))
                .webUrl(jsonParser.getString(node, "web_url"))
                .filesChanged(node.has("changes_count") ? node.get("changes_count").asInt() : 0)
                .commitShas(commitShas)
                .build();
    }

    public static OrganizationResponse toOrganization(JsonNode node, JsonResponseParser jsonParser) {
        return OrganizationResponse.builder()
                .id(String.valueOf(node.get("id").asLong()))
                .name(node.get("full_path").asText())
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

    private static PullRequestState mapMergeRequestState(String state) {
        if (state == null) {
            return PullRequestState.OPEN;
        }
        return switch (state.toLowerCase()) {
            case "opened" -> PullRequestState.OPEN;
            case "merged" -> PullRequestState.MERGED;
            case "closed", "locked" -> PullRequestState.CLOSED;
            default -> PullRequestState.OPEN;
        };
    }
}
