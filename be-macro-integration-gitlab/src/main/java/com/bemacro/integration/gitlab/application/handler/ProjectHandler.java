package com.bemacro.integration.gitlab.application.handler;

import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.gitlab.domain.GitLabEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles project listing for GitLab.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProjectHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    public List<RepositoryResponse> listProjects(String token, String groupId, boolean isPersonal) {
        List<RepositoryResponse> projects = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        String baseUrl;
        if (isPersonal) {
            baseUrl = GitLabEndpoint.USER_PROJECTS.toUrl(null).replace("{userId}", groupId);
        } else {
            baseUrl = GitLabEndpoint.GROUP_PROJECTS.toUrl(null).replace("{groupId}", groupId);
        }

        String url = baseUrl + "?per_page=100&order_by=updated_at&include_subgroups=true";
        int page = 1;

        while (true) {
            try {
                String pagedUrl = url + "&page=" + page;
                String response = httpClient.get(pagedUrl, headers);
                JsonNode projectsArray = jsonParser.parse(response);

                if (!projectsArray.isArray() || projectsArray.isEmpty()) break;

                for (JsonNode projectNode : projectsArray) {
                    projects.add(RepositoryResponse.builder()
                            .id(String.valueOf(projectNode.get("id").asLong()))
                            .name(projectNode.get("name").asText())
                            .fullName(projectNode.get("path_with_namespace").asText())
                            .description(jsonParser.getString(projectNode, "description"))
                            .isPrivate("private".equals(jsonParser.getString(projectNode, "visibility")))
                            .defaultBranch(jsonParser.getString(projectNode, "default_branch"))
                            .cloneUrl(jsonParser.getString(projectNode, "http_url_to_repo"))
                            .build());
                }

                if (projectsArray.size() < 100) break;
                page++;

            } catch (Exception e) {
                log.error("Failed to fetch projects for group {}", groupId, e);
                break;
            }
        }

        log.info("Fetched {} projects for group {}", projects.size(), groupId);
        return projects;
    }

    private HttpHeaders createHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("PRIVATE-TOKEN", token);
        return headers;
    }
}
