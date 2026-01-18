package com.bemacro.integration.github.application.handler;

import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.github.domain.GitHubEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles repository listing for GitHub.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RepositoryHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    public List<RepositoryResponse> listRepositories(String token, String orgOrUsername, boolean isPersonal) {
        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        String baseUrl;
        if (isPersonal) {
            baseUrl = GitHubEndpoint.USER_REPOS.toUrl(null).replace("{username}", orgOrUsername);
        } else {
            baseUrl = GitHubEndpoint.ORG_REPOS.toUrl(null).replace("{org}", orgOrUsername);
        }

        String url = baseUrl + "?per_page=100&sort=updated";
        int page = 1;
        boolean hasMore = true;

        while (hasMore) {
            try {
                String pagedUrl = url + "&page=" + page;
                String response = httpClient.get(pagedUrl, headers);
                JsonNode reposArray = jsonParser.parse(response);

                if (!reposArray.isArray() || reposArray.isEmpty()) {
                    hasMore = false;
                    continue;
                }

                for (JsonNode repoNode : reposArray) {
                    repositories.add(RepositoryResponse.builder()
                            .id(String.valueOf(repoNode.get("id").asLong()))
                            .name(repoNode.get("name").asText())
                            .fullName(repoNode.get("full_name").asText())
                            .description(jsonParser.getString(repoNode, "description"))
                            .isPrivate(repoNode.get("private").asBoolean())
                            .defaultBranch(jsonParser.getString(repoNode, "default_branch"))
                            .cloneUrl(jsonParser.getString(repoNode, "clone_url"))
                            .build());
                }

                if (reposArray.size() < 100) {
                    hasMore = false;
                } else {
                    page++;
                }

            } catch (Exception e) {
                log.error("Failed to fetch repositories for {}", orgOrUsername, e);
                hasMore = false;
            }
        }

        log.info("Fetched {} repositories for {}", repositories.size(), orgOrUsername);
        return repositories;
    }

    private HttpHeaders createHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set("Accept", "application/vnd.github+json");
        headers.set("X-GitHub-Api-Version", "2022-11-28");
        return headers;
    }
}
