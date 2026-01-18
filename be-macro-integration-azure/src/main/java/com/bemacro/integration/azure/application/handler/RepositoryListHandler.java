package com.bemacro.integration.azure.application.handler;

import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.azure.domain.AzureDevOpsEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Handles repository listing for Azure DevOps.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RepositoryListHandler {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    public List<RepositoryResponse> listRepositories(String pat, String organization, String project) {
        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createHeaders(pat);

        String url = AzureDevOpsEndpoint.REPOSITORIES.toUrl(null)
                .replace("{organization}", organization)
                .replace("{project}", project);
        
        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode repos = root.get("value");

            if (repos != null && repos.isArray()) {
                for (JsonNode repoNode : repos) {
                    repositories.add(RepositoryResponse.builder()
                            .id(repoNode.get("id").asText())
                            .name(repoNode.get("name").asText())
                            .fullName(organization + "/" + project + "/" + repoNode.get("name").asText())
                            .isPrivate(true)  // Azure DevOps repos are typically private
                            .defaultBranch(jsonParser.getString(repoNode, "defaultBranch"))
                            .cloneUrl(jsonParser.getString(repoNode, "remoteUrl"))
                            .build());
                }
            }
        } catch (Exception e) {
            log.error("Failed to fetch repositories for {}/{}", organization, project, e);
        }

        log.info("Fetched {} repositories for {}/{}", repositories.size(), organization, project);
        return repositories;
    }

    public List<ProjectInfo> listProjects(String pat, String organization) {
        List<ProjectInfo> projects = new ArrayList<>();
        HttpHeaders headers = createHeaders(pat);

        String url = AzureDevOpsEndpoint.PROJECTS.toUrl(null)
                .replace("{organization}", organization);
        
        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode projectsArray = root.get("value");

            if (projectsArray != null && projectsArray.isArray()) {
                for (JsonNode projectNode : projectsArray) {
                    projects.add(new ProjectInfo(
                            projectNode.get("id").asText(),
                            projectNode.get("name").asText()
                    ));
                }
            }
        } catch (Exception e) {
            log.error("Failed to fetch projects for {}", organization, e);
        }

        return projects;
    }

    public record ProjectInfo(String id, String name) {}

    private HttpHeaders createHeaders(String pat) {
        HttpHeaders headers = new HttpHeaders();
        String auth = Base64.getEncoder().encodeToString((":" + pat).getBytes(StandardCharsets.UTF_8));
        headers.set("Authorization", "Basic " + auth);
        return headers;
    }
}
