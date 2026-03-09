package com.bemacro.integration.specification.azure;

import com.bemacro.integration.core.application.port.output.IntegrationSpecificationPort;
import com.bemacro.integration.core.infrastructure.http.HeaderFactories;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.presentation.model.specification.Board;
import com.bemacro.integration.core.presentation.model.specification.BoardConfig;
import com.bemacro.integration.core.presentation.model.specification.Project;
import com.bemacro.integration.core.presentation.model.specification.Sprint;
import com.bemacro.integration.core.presentation.model.specification.Team;
import com.bemacro.integration.core.presentation.model.specification.WorkItem;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Azure DevOps Boards integration for specification (boards, projects, work items).
 * Uses WIQL queries for work item discovery and batch fetching for work item details.
 */
@Slf4j
@Service("azure_devops")
@RequiredArgsConstructor
public class AzureBoardService implements IntegrationSpecificationPort {

    private static final int WORK_ITEM_BATCH_SIZE = 200;
    private static final DateTimeFormatter AZURE_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC);

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    // ==================== Connection ====================

    @Override
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String token = extractToken(request.getCredentials());
        HttpHeaders headers = HeaderFactories.basicAuth(token);

        try {
            String response = httpClient.get(AzureBoardEndpoint.PROFILE.getTemplate(), headers);
            JsonNode root = jsonParser.parse(response);
            String displayName = jsonParser.getString(root, "displayName", "Unknown");
            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(displayName)
                    .message("Connected to Azure DevOps as " + displayName)
                    .build();
        } catch (Exception e) {
            log.error("Azure DevOps connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }

    // ==================== Projects ====================

    @Override
    public List<Project> listProjects(String url, String token, String query) {
        String organization = parseOrganization(url);
        HttpHeaders headers = HeaderFactories.basicAuth(token);

        String endpoint = AzureBoardEndpoint.PROJECTS.toUrl(organization);
        String response = httpClient.get(endpoint, headers);
        JsonNode root = jsonParser.parse(response);
        JsonNode values = root.path("value");

        List<Project> projects = new ArrayList<>();
        if (values.isArray()) {
            for (JsonNode node : values) {
                Project project = AzureBoardMappers.toProject(node, jsonParser);
                if (StringUtils.isBlank(query) || StringUtils.containsIgnoreCase(project.getName(), query)) {
                    projects.add(project);
                }
            }
        }
        return projects;
    }

    // ==================== Boards ====================

    @Override
    public List<Board> listBoards(String url, String token, String query) {
        UrlParts parts = parseOrgAndProject(url);
        HttpHeaders headers = HeaderFactories.basicAuth(token);

        String endpoint = AzureBoardEndpoint.BOARDS.toUrl(parts.organization, parts.project);
        String response = httpClient.get(endpoint, headers);
        JsonNode root = jsonParser.parse(response);
        JsonNode values = root.path("value");

        List<Board> boards = new ArrayList<>();
        if (values.isArray()) {
            for (JsonNode node : values) {
                Board board = AzureBoardMappers.toBoard(node, jsonParser);
                if (StringUtils.isBlank(query) || StringUtils.containsIgnoreCase(board.getName(), query)) {
                    boards.add(board);
                }
            }
        }
        return boards;
    }

    // ==================== Board Configuration ====================

    @Override
    public BoardConfig getBoardConfiguration(String url, String token, String boardId) {
        UrlParts parts = parseOrgAndProject(url);
        HttpHeaders headers = HeaderFactories.basicAuth(token);

        String endpoint = AzureBoardEndpoint.BOARD_COLUMNS.toUrl(parts.organization, parts.project, boardId);
        String response = httpClient.get(endpoint, headers);
        JsonNode boardDetail = jsonParser.parse(response);

        return AzureBoardMappers.toBoardConfig(boardDetail, boardId, jsonParser);
    }

    // ==================== Sprints (Iterations) ====================

    @Override
    public List<Sprint> listSprints(String url, String token, String boardId, String query) {
        UrlParts parts = parseOrgAndProject(url);
        HttpHeaders headers = HeaderFactories.basicAuth(token);

        // Fetch iterations for the default team (project name = default team name in Azure DevOps)
        String endpoint = AzureBoardEndpoint.ITERATIONS.toUrl(parts.organization, parts.project, parts.project);
        String response = httpClient.get(endpoint, headers);
        JsonNode root = jsonParser.parse(response);
        JsonNode values = root.path("value");

        List<Sprint> sprints = new ArrayList<>();
        if (values.isArray()) {
            for (JsonNode node : values) {
                Sprint sprint = AzureBoardMappers.toSprint(node, jsonParser, boardId);
                if (StringUtils.isBlank(query) || StringUtils.containsIgnoreCase(sprint.getName(), query)) {
                    sprints.add(sprint);
                }
            }
        }
        return sprints;
    }

    // ==================== Teams ====================

    @Override
    public List<Team> listTeams(String url, String token, String projectKey, String query) {
        String organization = parseOrganization(url);
        HttpHeaders headers = HeaderFactories.basicAuth(token);

        String endpoint = AzureBoardEndpoint.TEAMS.toUrl(organization, projectKey);
        String response = httpClient.get(endpoint, headers);
        JsonNode root = jsonParser.parse(response);
        JsonNode values = root.path("value");

        List<Team> teams = new ArrayList<>();
        if (values.isArray()) {
            for (JsonNode node : values) {
                Team team = AzureBoardMappers.toTeam(node, jsonParser, projectKey, projectKey);
                if (StringUtils.isBlank(query) || StringUtils.containsIgnoreCase(team.getName(), query)) {
                    teams.add(team);
                }
            }
        }
        return teams;
    }

    // ==================== Area Paths ====================

    @Override
    public List<String> listAreaPaths(String url, String token, String projectKey) {
        UrlParts parts = parseOrgAndProject(url);
        HttpHeaders headers = HeaderFactories.basicAuth(token);

        String endpoint = AzureBoardEndpoint.AREA_PATHS.toUrl(parts.organization, projectKey);
        String response = httpClient.get(endpoint, headers);
        JsonNode root = jsonParser.parse(response);

        return AzureBoardMappers.flattenAreaPaths(root, "");
    }

    // ==================== Work Items ====================

    @Override
    public List<WorkItem> fetchWorkItems(String url, String token, String projectKey,
                                         String boardId, Instant since) {
        return fetchWorkItemsWithOptions(url, token, projectKey, boardId, since, Collections.emptyMap());
    }

    @Override
    public List<WorkItem> fetchWorkItemsWithOptions(String url, String token, String projectKey,
                                                    String boardId, Instant since, Map<String, Object> options) {
        UrlParts parts = parseOrgAndProject(url);
        HttpHeaders headers = HeaderFactories.basicAuth(token);

        // Step 1: Execute WIQL query to get work item IDs
        List<Integer> workItemIds = executeWiqlQuery(parts.organization, projectKey, since, headers);
        if (workItemIds.isEmpty()) {
            return Collections.emptyList();
        }

        // Step 2: Batch-fetch work item details
        List<WorkItem> workItems = batchFetchWorkItems(parts.organization, projectKey, workItemIds, headers);

        log.debug("Fetched {} work items from Azure DevOps for project {} since {}",
                workItems.size(), projectKey, since);
        return workItems;
    }

    // ==================== WIQL + Batch Fetch ====================

    private List<Integer> executeWiqlQuery(String organization, String projectKey,
                                           Instant since, HttpHeaders headers) {
        String wiql = buildWiqlQuery(projectKey, since);
        String endpoint = AzureBoardEndpoint.WIQL.toUrl(organization, projectKey);

        Map<String, String> body = Map.of("query", wiql);
        String response = httpClient.post(endpoint, body, headers);
        JsonNode root = jsonParser.parse(response);
        JsonNode workItemsNode = root.path("workItems");

        List<Integer> ids = new ArrayList<>();
        if (workItemsNode.isArray()) {
            for (JsonNode item : workItemsNode) {
                ids.add(item.path("id").asInt());
            }
        }
        return ids;
    }

    private List<WorkItem> batchFetchWorkItems(String organization, String projectKey,
                                               List<Integer> workItemIds, HttpHeaders headers) {
        List<WorkItem> workItems = new ArrayList<>();
        String endpoint = AzureBoardEndpoint.WORK_ITEMS_BATCH.toUrl(organization, projectKey);

        for (int startIndex = 0; startIndex < workItemIds.size(); startIndex += WORK_ITEM_BATCH_SIZE) {
            int endIndex = Math.min(startIndex + WORK_ITEM_BATCH_SIZE, workItemIds.size());
            List<Integer> batchIds = workItemIds.subList(startIndex, endIndex);

            Map<String, Object> body = Map.of(
                    "ids", batchIds,
                    "$expand", "All"
            );

            String response = httpClient.post(endpoint, body, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.path("value");

            if (values.isArray()) {
                for (JsonNode node : values) {
                    workItems.add(AzureBoardMappers.toWorkItem(node, jsonParser, projectKey));
                }
            }
        }

        return workItems;
    }

    // ==================== Helpers ====================

    private String buildWiqlQuery(String projectKey, Instant since) {
        StringBuilder wiql = new StringBuilder();
        wiql.append("SELECT [System.Id] FROM WorkItems WHERE [System.TeamProject] = '")
                .append(projectKey).append("'");

        if (since != null) {
            String sinceFormatted = AZURE_DATE_FORMATTER.format(since);
            wiql.append(" AND [System.ChangedDate] >= '").append(sinceFormatted).append("'");
        }

        wiql.append(" ORDER BY [System.ChangedDate] ASC");
        return wiql.toString();
    }

    /**
     * Extracts organization name from Azure DevOps URL.
     * Expected formats: https://dev.azure.com/{org} or https://dev.azure.com/{org}/{project}
     */
    private String parseOrganization(String url) {
        String[] segments = extractPathSegments(url);
        if (segments.length > 0) {
            return segments[0];
        }
        return url;
    }

    /**
     * Extracts organization and project from Azure DevOps URL.
     */
    private UrlParts parseOrgAndProject(String url) {
        String[] segments = extractPathSegments(url);
        String organization = segments.length > 0 ? segments[0] : "";
        String project = segments.length > 1 ? segments[1] : "";
        return new UrlParts(organization, project);
    }

    private String[] extractPathSegments(String url) {
        if (StringUtils.isBlank(url)) {
            return new String[0];
        }
        // Remove protocol and host, extract path after dev.azure.com/
        String path = url.replaceFirst("https?://[^/]+/", "");
        // Remove trailing slashes and query params
        int queryIndex = path.indexOf('?');
        if (queryIndex >= 0) {
            path = path.substring(0, queryIndex);
        }
        while (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        if (path.isEmpty()) {
            return new String[0];
        }
        return path.split("/");
    }

    private String extractToken(Map<String, String> credentials) {
        if (credentials == null) {
            return "";
        }
        return credentials.getOrDefault("token", credentials.getOrDefault("pat", ""));
    }

    private record UrlParts(String organization, String project) {
    }
}
