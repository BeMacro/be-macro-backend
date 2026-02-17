package com.bemacro.integration.azure.specification.application.handler;

import com.bemacro.integration.azure.specification.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.specification.Team;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

/**
 * Handler for Azure DevOps Team and Area Path HTTP operations.
 * Teams scope boards, iterations, and area paths within a project.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TeamHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    /**
     * Lists all teams for a project.
     *
     * @param pat          Personal Access Token
     * @param organization Azure DevOps organization
     * @param project      Azure DevOps project name
     * @return List of teams
     */
    public List<Team> listTeams(String pat, String organization, String project) {
        HttpHeaders headers = createHeaders(pat);
        String url = AzureDevOpsEndpoint.TEAMS.toUrl(null, organization, project);

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            return mapTeamsResponse(root, project);
        } catch (Exception e) {
            log.error("Failed to list teams for {}/{}", organization, project, e);
            return Collections.emptyList();
        }
    }

    /**
     * Lists all area paths for a project.
     * Returns flat list of area path strings (e.g., "Project\\Area1\\SubArea").
     *
     * @param pat          Personal Access Token
     * @param organization Azure DevOps organization
     * @param project      Azure DevOps project name
     * @return List of area path strings
     */
    public List<String> listAreaPaths(String pat, String organization, String project) {
        HttpHeaders headers = createHeaders(pat);
        String url = AzureDevOpsEndpoint.AREA_PATHS.toUrl(null, organization, project);

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            return flattenAreaPaths(root, "");
        } catch (Exception e) {
            log.error("Failed to list area paths for {}/{}", organization, project, e);
            return Collections.emptyList();
        }
    }

    private List<Team> mapTeamsResponse(JsonNode root, String projectName) {
        List<Team> teams = new ArrayList<>();
        JsonNode valueNode = root.path("value");

        if (valueNode.isArray()) {
            for (JsonNode teamNode : valueNode) {
                teams.add(Team.builder()
                        .id(teamNode.path("id").asText())
                        .name(teamNode.path("name").asText())
                        .description(teamNode.path("description").asText(null))
                        .projectId(teamNode.path("projectId").asText(null))
                        .projectName(projectName)
                        .build());
            }
        }

        log.debug("Mapped {} teams for project {}", teams.size(), projectName);
        return teams;
    }

    /**
     * Recursively flattens the area path tree into a list of full paths.
     */
    private List<String> flattenAreaPaths(JsonNode node, String parentPath) {
        List<String> paths = new ArrayList<>();

        String name = node.path("name").asText("");
        String currentPath = parentPath.isEmpty() ? name : parentPath + "\\" + name;

        // Add current path (skip root if it's the project name)
        if (!parentPath.isEmpty()) {
            paths.add(currentPath);
        }

        // Process children recursively
        JsonNode children = node.path("children");
        if (children.isArray()) {
            for (JsonNode child : children) {
                paths.addAll(flattenAreaPaths(child, currentPath));
            }
        }

        return paths;
    }

    private HttpHeaders createHeaders(String pat) {
        HttpHeaders headers = new HttpHeaders();
        String auth = Base64.getEncoder().encodeToString((":" + pat).getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + auth);
        return headers;
    }
}
