package com.bemacro.integration.bitbucket.application.handler;

import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.bitbucket.domain.BitbucketEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles repository listing for Bitbucket.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RepositoryListHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    public List<RepositoryResponse> listRepositories(String token, String workspace) {
        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        String url = BitbucketEndpoint.WORKSPACE_REPOS.toUrl(null).replace("{workspace}", workspace);
        
        while (url != null) {
            try {
                String response = httpClient.get(url, headers);
                JsonNode root = jsonParser.parse(response);
                JsonNode values = root.get("values");

                if (values != null && values.isArray()) {
                    for (JsonNode repoNode : values) {
                        repositories.add(RepositoryResponse.builder()
                                .id(repoNode.get("uuid").asText())
                                .name(repoNode.get("name").asText())
                                .fullName(repoNode.get("full_name").asText())
                                .description(jsonParser.getString(repoNode, "description"))
                                .isPrivate(repoNode.get("is_private").asBoolean())
                                .defaultBranch(jsonParser.getString(repoNode.path("mainbranch"), "name"))
                                .cloneUrl(getCloneUrl(repoNode))
                                .build());
                    }
                }

                // Pagination
                JsonNode next = root.get("next");
                url = (next != null && !next.isNull()) ? next.asText() : null;

            } catch (Exception e) {
                log.error("Failed to fetch repositories for workspace {}", workspace, e);
                url = null;
            }
        }

        log.info("Fetched {} repositories for workspace {}", repositories.size(), workspace);
        return repositories;
    }

    private String getCloneUrl(JsonNode repoNode) {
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

    private HttpHeaders createHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }
}
