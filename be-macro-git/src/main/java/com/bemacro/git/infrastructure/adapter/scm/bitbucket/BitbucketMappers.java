package com.bemacro.git.infrastructure.adapter.scm.bitbucket;

import com.bemacro.git.domain.valueobject.constants.PullRequestState;
import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.PullRequestResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.http.engine.FetchContext;
import com.bemacro.http.parser.IntegrationParseUtils;
import com.bemacro.http.parser.JsonResponseParser;
import tools.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class BitbucketMappers {

    private BitbucketMappers() {
    }

    public static RepositoryResponse toRepository(JsonNode node, JsonResponseParser jsonParser) {
        String defaultBranch = jsonParser.getString(node.path("mainbranch"), "name");
        String cloneUrl = getCloneUrl(node, jsonParser);

        return RepositoryResponse.builder()
                .id(node.get("uuid").asText())
                .name(node.get("name").asText())
                .fullName(node.get("full_name").asText())
                .description(jsonParser.getString(node, "description"))
                .isPrivate(node.get("is_private").asBoolean())
                .defaultBranch(defaultBranch)
                .cloneUrl(cloneUrl)
                .build();
    }

    public static PullRequestResponse toPullRequest(JsonNode node, FetchContext ctx) {
        JsonResponseParser jsonParser = ctx.jsonParser();

        String stateStr = jsonParser.getString(node, "state");
        PullRequestState prState = mapBitbucketState(stateStr);

        String authorName = null;
        String authorUsername = null;
        if (node.has("author") && !node.get("author").isNull()) {
            JsonNode author = node.get("author");
            authorName = jsonParser.getString(author, "display_name");
            if (author.has("nickname")) {
                authorUsername = jsonParser.getString(author, "nickname");
            }
        }

        String sourceBranch = null;
        if (node.has("source") && !node.get("source").isNull()) {
            JsonNode source = node.get("source");
            if (source.has("branch")) {
                sourceBranch = jsonParser.getString(source.get("branch"), "name");
            }
        }

        String targetBranch = null;
        if (node.has("destination") && !node.get("destination").isNull()) {
            JsonNode dest = node.get("destination");
            if (dest.has("branch")) {
                targetBranch = jsonParser.getString(dest.get("branch"), "name");
            }
        }

        String webUrl = null;
        if (node.has("links") && node.get("links").has("html")) {
            webUrl = jsonParser.getString(node.get("links").get("html"), "href");
        }

        return PullRequestResponse.builder()
                .externalId(String.valueOf(node.get("id").asLong()))
                .number(node.get("id").asInt())
                .title(jsonParser.getString(node, "title"))
                .description(jsonParser.getString(node, "description"))
                .authorName(authorName)
                .authorUsername(authorUsername)
                .sourceBranch(sourceBranch)
                .targetBranch(targetBranch)
                .state(prState)
                .isDraft(false)
                .createdAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(node, "created_on")))
                .updatedAt(IntegrationParseUtils.parseTimestamp(jsonParser.getString(node, "updated_on")))
                .mergedAt("MERGED".equalsIgnoreCase(stateStr)
                        ? IntegrationParseUtils.parseTimestamp(jsonParser.getString(node, "updated_on"))
                        : null)
                .webUrl(webUrl)
                .commentsCount(node.has("comment_count") ? node.get("comment_count").asInt() : 0)
                .build();
    }

    public static OrganizationResponse toWorkspace(JsonNode node, JsonResponseParser jsonParser) {
        return OrganizationResponse.builder()
                .id(node.get("slug").asText())
                .name(node.get("name").asText())
                .avatarUrl(jsonParser.getString(node.path("links").path("avatar"), "href"))
                .repositoryCount(0)
                .build();
    }

    private static PullRequestState mapBitbucketState(String state) {
        return switch (state != null ? state.toUpperCase() : "") {
            case "OPEN" -> PullRequestState.OPEN;
            case "MERGED" -> PullRequestState.MERGED;
            case "DECLINED", "SUPERSEDED" -> PullRequestState.CLOSED;
            default -> {
                log.warn("Unknown Bitbucket PR state '{}', defaulting to OPEN", state);
                yield PullRequestState.OPEN;
            }
        };
    }

    private static String getCloneUrl(JsonNode repoNode, JsonResponseParser jsonParser) {
        JsonNode links = repoNode.path("links").path("clone");
        if (links.isArray()) {
            for (JsonNode link : links) {
                if ("https".equals(jsonParser.getString(link, "name"))) {
                    return jsonParser.getString(link, "href");
                }
            }
        }
        return null;
    }
}