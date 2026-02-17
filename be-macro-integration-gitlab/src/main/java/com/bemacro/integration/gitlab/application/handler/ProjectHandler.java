package com.bemacro.integration.gitlab.application.handler;

import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.gitlab.domain.GitLabEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handles project listing for GitLab.
 */
@Slf4j
@Component("gitlabProjectHandler")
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

    /**
     * Lists all projects accessible to the authenticated user.
     * Returns first 100 projects sorted alphabetically by name.
     */
    public List<RepositoryResponse> listAccessibleProjects(String token) {
        List<RepositoryResponse> projects = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        // GitLab /projects?membership=true returns all projects user is member of
        String url = GitLabEndpoint.ACCESSIBLE_PROJECTS.toUrl(null)
                + "?membership=true"
                + "&per_page=100"
                + "&order_by=name"
                + "&sort=asc";

        try {
            String response = httpClient.get(url, headers);
            JsonNode projectsArray = jsonParser.parse(response);

            if (projectsArray.isArray()) {
                for (JsonNode projectNode : projectsArray) {
                    projects.add(parseProject(projectNode));
                }
            }

            log.debug("Fetched {} accessible projects", projects.size());
        } catch (Exception e) {
            log.error("Failed to fetch accessible projects", e);
        }

        return projects;
    }

    /**
     * Searches all accessible projects.
     */
    public List<RepositoryResponse> searchAccessibleProjects(String token, String query) {
        List<RepositoryResponse> projects = new ArrayList<>();
        HttpHeaders headers = createHeaders(token);

        if (query == null || query.isBlank()) {
            return listAccessibleProjects(token);
        }

        String url = GitLabEndpoint.ACCESSIBLE_PROJECTS.toUrl(null)
                + "?membership=true"
                + "&search=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
                + "&per_page=100"
                + "&order_by=name"
                + "&sort=asc";

        try {
            String response = httpClient.get(url, headers);
            JsonNode projectsArray = jsonParser.parse(response);

            if (projectsArray.isArray()) {
                for (JsonNode projectNode : projectsArray) {
                    projects.add(parseProject(projectNode));
                }
            }

            log.debug("Search found {} accessible projects for query={}", projects.size(), query);
        } catch (Exception e) {
            log.error("Failed to search accessible projects with query {}", query, e);
        }

        return projects;
    }

    /**
     * Verifies if the token has access to a project specified by URL.
     * Parses the URL to extract project path and checks access.
     */
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        // Parse GitLab URL to extract project path
        // Supports: https://gitlab.com/group/project, https://gitlab.com/group/subgroup/project
        Pattern pattern = Pattern.compile("gitlab\\.com[/:](.+?)(?:\\.git)?/?$");
        Matcher matcher = pattern.matcher(repositoryUrl);

        if (!matcher.find()) {
            return RepositoryVerificationResponse.failure("Invalid GitLab repository URL format");
        }

        String projectPath = matcher.group(1);
        String encodedPath = URLEncoder.encode(projectPath, StandardCharsets.UTF_8);

        HttpHeaders headers = createHeaders(token);
        String url = GitLabEndpoint.PROJECT.toUrl(null).replace("{projectId}", encodedPath);

        try {
            String response = httpClient.get(url, headers);
            JsonNode projectNode = jsonParser.parse(response);

            String fullName = projectNode.get("path_with_namespace").asText();
            String projectName = projectNode.get("name").asText();
            String defaultBranch = jsonParser.getString(projectNode, "default_branch");
            String visibility = jsonParser.getString(projectNode, "visibility");
            boolean isPrivate = "private".equals(visibility);

            // Extract namespace (group) from path_with_namespace
            String namespace = fullName.contains("/")
                    ? fullName.substring(0, fullName.lastIndexOf('/'))
                    : fullName;

            log.info("Project verified successfully: {}", fullName);
            return RepositoryVerificationResponse.success(
                    "GITLAB",
                    namespace,
                    projectName,
                    fullName,
                    defaultBranch != null ? defaultBranch : "main",
                    isPrivate
            );
        } catch (Exception e) {
            log.error("Failed to verify project: {} - {}", repositoryUrl, e.getMessage());
            return RepositoryVerificationResponse.failure(
                    "Project not found or token lacks access: " + e.getMessage()
            );
        }
    }

    private RepositoryResponse parseProject(JsonNode projectNode) {
        return RepositoryResponse.builder()
                .id(String.valueOf(projectNode.get("id").asLong()))
                .name(projectNode.get("name").asText())
                .fullName(projectNode.get("path_with_namespace").asText())
                .description(jsonParser.getString(projectNode, "description"))
                .isPrivate("private".equals(jsonParser.getString(projectNode, "visibility")))
                .defaultBranch(jsonParser.getString(projectNode, "default_branch"))
                .cloneUrl(jsonParser.getString(projectNode, "http_url_to_repo"))
                .build();
    }

    private HttpHeaders createHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("PRIVATE-TOKEN", token);
        return headers;
    }
}
