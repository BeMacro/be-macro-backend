package com.bemacro.git.infrastructure.adapter.scm.azure;

import com.bemacro.git.domain.valueobject.constants.PullRequestState;
import com.bemacro.git.domain.valueobject.constants.ReviewState;
import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.PullRequestResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.http.engine.FetchContext;
import com.bemacro.http.parser.IntegrationParseUtils;
import com.bemacro.http.parser.JsonResponseParser;
import tools.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class AzureMappers {

    private AzureMappers() {
    }

    public static RepositoryResponse toRepository(JsonNode node, JsonResponseParser jsonParser,
                                                    String organization, String project) {
        String defaultBranch = jsonParser.getString(node, "defaultBranch");
        if (defaultBranch != null && defaultBranch.startsWith("refs/heads/")) {
            defaultBranch = defaultBranch.substring("refs/heads/".length());
        }

        return RepositoryResponse.builder()
                .id(node.get("id").asText())
                .name(node.get("name").asText())
                .fullName(organization + "/" + project + "/" + node.get("name").asText())
                .isPrivate(true)
                .defaultBranch(defaultBranch)
                .cloneUrl(jsonParser.getString(node, "remoteUrl"))
                .build();
    }

    public static PullRequestResponse toPullRequest(JsonNode node, FetchContext ctx) {
        JsonResponseParser jsonParser = ctx.jsonParser();

        String status = jsonParser.getString(node, "status");
        boolean isDraft = node.has("isDraft") && node.get("isDraft").asBoolean();

        String sourceBranch = jsonParser.getString(node, "sourceRefName");
        String targetBranch = jsonParser.getString(node, "targetRefName");
        if (sourceBranch != null && sourceBranch.startsWith("refs/heads/")) {
            sourceBranch = sourceBranch.substring("refs/heads/".length());
        }
        if (targetBranch != null && targetBranch.startsWith("refs/heads/")) {
            targetBranch = targetBranch.substring("refs/heads/".length());
        }

        String authorName = null;
        String authorEmail = null;
        if (node.has("createdBy") && !node.get("createdBy").isNull()) {
            JsonNode createdBy = node.get("createdBy");
            authorName = jsonParser.getString(createdBy, "displayName");
            authorEmail = jsonParser.getString(createdBy, "uniqueName");
        }

        String lastMergeCommitId = null;
        if (node.has("lastMergeCommit") && !node.get("lastMergeCommit").isNull()) {
            lastMergeCommitId = jsonParser.getString(node.get("lastMergeCommit"), "commitId");
        }

        String mergeStatus = jsonParser.getString(node, "mergeStatus");
        Boolean hasConflicts = "conflicts".equalsIgnoreCase(mergeStatus);

        String closedDateStr = jsonParser.getString(node, "closedDate");
        var closedDate = IntegrationParseUtils.parseTimestamp(closedDateStr);

        String webUrl = null;
        if (node.has("url")) {
            String apiUrl = node.get("url").asText();
            webUrl = apiUrl.replace("/_apis/git/pullRequests/", "/_git/repository/pullrequest/");
        }

        return PullRequestResponse.builder()
                .externalId(String.valueOf(node.get("pullRequestId").asInt()))
                .number(node.get("pullRequestId").asInt())
                .title(jsonParser.getString(node, "title"))
                .description(jsonParser.getString(node, "description"))
                .authorName(authorName)
                .authorEmail(authorEmail)
                .sourceBranch(sourceBranch)
                .targetBranch(targetBranch)
                .state(mapAzureStatus(status, isDraft))
                .isDraft(isDraft)
                .createdAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(node, "creationDate")))
                .closedAt(closedDate)
                .mergedAt("completed".equalsIgnoreCase(status) ? closedDate : null)
                .mergeCommitSha(lastMergeCommitId)
                .webUrl(webUrl)
                .hasConflicts(hasConflicts)
                .build();
    }

    public static OrganizationResponse toOrganization(JsonNode node, JsonResponseParser jsonParser) {
        return OrganizationResponse.builder()
                .id(node.get("accountName").asText())
                .name(node.get("accountName").asText())
                .repositoryCount(0)
                .build();
    }

    public static ReviewState toCoreReviewState(int vote) {
        if (vote > 0) {
            return ReviewState.APPROVED;
        } else if (vote < 0) {
            return ReviewState.CHANGES_REQUESTED;
        }
        return ReviewState.PENDING;
    }

    private static PullRequestState mapAzureStatus(String status, boolean isDraft) {
        if (isDraft) {
            return PullRequestState.DRAFT;
        }
        return switch (status != null ? status.toLowerCase() : "") {
            case "active" -> PullRequestState.OPEN;
            case "completed" -> PullRequestState.MERGED;
            case "abandoned" -> PullRequestState.CLOSED;
            default -> {
                log.warn("Unknown Azure DevOps PR status '{}', defaulting to OPEN", status);
                yield PullRequestState.OPEN;
            }
        };
    }
}