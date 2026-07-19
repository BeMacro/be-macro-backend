package com.bemacro.specification.infrastructure.adapter.board.jira;

import com.bemacro.http.client.HeaderFactories;
import com.bemacro.http.client.IntegrationHttpClient;
import com.bemacro.http.parser.JsonResponseParser;
import com.bemacro.http.model.TestConnectionRequest;
import com.bemacro.http.model.TestConnectionResponse;
import com.bemacro.specification.application.port.output.BoardIntegrationPort;
import com.bemacro.specification.presentation.dto.board.Board;
import com.bemacro.specification.presentation.dto.board.BoardConfig;
import com.bemacro.specification.presentation.dto.board.BoardStatus;
import com.bemacro.specification.presentation.dto.board.Project;
import com.bemacro.specification.presentation.dto.board.Sprint;
import com.bemacro.specification.presentation.dto.board.WorkItem;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import com.bemacro.exception.BusinessException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Jira Cloud/Server integration for specification (boards, projects, work items).
 * Uses manual pagination with startAt for JQL search; direct HTTP calls for all endpoints.
 */
@Slf4j
@Service("jira")
@RequiredArgsConstructor
public class JiraService implements BoardIntegrationPort {

    private static final int MAX_RESULTS_PROJECTS = 100;
    private static final int MAX_RESULTS_BOARDS = 50;
    private static final int MAX_RESULTS_SPRINTS = 50;
    private static final int MAX_RESULTS_ISSUES = 100;
    private static final DateTimeFormatter JIRA_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneOffset.UTC);

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    @Override
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String token = extractToken(request.getCredentials());
        String url = request.getUrl();
        HttpHeaders headers = createAuthHeaders(token);

        try {
            String response = httpClient.get(JiraEndpoint.MYSELF.toUrl(url), headers);
            JsonNode root = jsonParser.parse(response);
            String displayName = jsonParser.getString(root, "displayName", "Unknown");
            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(displayName)
                    .message("Connected to Jira as " + displayName)
                    .build();
        } catch (BusinessException e) {
            log.error("Jira connection test failed for URL: {}", url, e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }

    @Override
    public List<Project> listProjects(String url, String token, String query) {
        HttpHeaders headers = createAuthHeaders(token);
        String endpoint = JiraEndpoint.PROJECTS.toUrl(url) + "?maxResults=" + MAX_RESULTS_PROJECTS;
        if (StringUtils.isNotBlank(query)) {
            endpoint += "&query=" + encodeParam(query);
        }

        String response = httpClient.get(endpoint, headers);
        JsonNode root = jsonParser.parse(response);
        JsonNode values = root.path("values");

        List<Project> projects = new ArrayList<>();
        if (values.isArray()) {
            for (JsonNode node : values) {
                projects.add(JiraMappers.toProject(node, jsonParser));
            }
        }
        return projects;
    }

    @Override
    public List<Board> listBoards(String url, String token, String query) {
        HttpHeaders headers = createAuthHeaders(token);
        List<Board> boards = new ArrayList<>();
        int startAt = 0;

        while (true) {
            String endpoint = JiraEndpoint.BOARDS.toUrl(url) + "?maxResults=" + MAX_RESULTS_BOARDS + "&startAt=" + startAt;
            if (StringUtils.isNotBlank(query)) {
                endpoint += "&name=" + encodeParam(query);
            }

            String response = httpClient.get(endpoint, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.path("values");

            if (!values.isArray() || values.isEmpty()) {
                break;
            }

            for (JsonNode node : values) {
                boards.add(JiraMappers.toBoard(node, jsonParser));
            }

            if (values.size() < MAX_RESULTS_BOARDS) {
                break;
            }
            startAt += MAX_RESULTS_BOARDS;
        }

        return boards;
    }

    @Override
    public BoardConfig getBoardConfiguration(String url, String token, String boardId) {
        HttpHeaders headers = createAuthHeaders(token);

        String statusResponse = httpClient.get(JiraEndpoint.STATUSES.toUrl(url), headers);
        JsonNode statusArray = jsonParser.parse(statusResponse);
        Map<String, BoardStatus> statusMap = JiraMappers.parseStatusMap(statusArray);

        String configResponse = httpClient.get(JiraEndpoint.BOARD_CONFIGURATION.toUrl(url, boardId), headers);
        JsonNode configNode = jsonParser.parse(configResponse);

        return JiraMappers.toBoardConfig(configNode, boardId, statusMap);
    }

    @Override
    public List<Sprint> listSprints(String url, String token, String boardId, String query) {
        HttpHeaders headers = createAuthHeaders(token);
        List<Sprint> sprints = new ArrayList<>();
        int startAt = 0;

        while (true) {
            String endpoint = JiraEndpoint.BOARD_SPRINTS.toUrl(url, boardId)
                    + "?maxResults=" + MAX_RESULTS_SPRINTS + "&startAt=" + startAt;

            String response = httpClient.get(endpoint, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode values = root.path("values");

            if (!values.isArray() || values.isEmpty()) {
                break;
            }

            for (JsonNode node : values) {
                Sprint sprint = JiraMappers.toSprint(node, jsonParser, boardId);
                if (StringUtils.isBlank(query) || StringUtils.containsIgnoreCase(sprint.getName(), query)) {
                    sprints.add(sprint);
                }
            }

            if (values.size() < MAX_RESULTS_SPRINTS) {
                break;
            }
            startAt += MAX_RESULTS_SPRINTS;
        }

        return sprints;
    }

    @Override
    public List<WorkItem> fetchWorkItems(String url, String token, String projectKey, String boardId, Instant since) {
        return fetchWorkItemsWithOptions(url, token, projectKey, boardId, since, Collections.emptyMap());
    }

    @Override
    public List<WorkItem> fetchWorkItemsWithOptions(String url, String token, String projectKey,
                                                    String boardId, Instant since, Map<String, Object> options) {
        HttpHeaders headers = createAuthHeaders(token);
        String jql = buildWorkItemJql(projectKey, since, options);
        String encodedJql = encodeParam(jql);

        List<WorkItem> workItems = new ArrayList<>();
        int startAt = 0;

        while (true) {
            String endpoint = JiraEndpoint.SEARCH_ISSUES.toUrl(url)
                    + "?jql=" + encodedJql
                    + "&maxResults=" + MAX_RESULTS_ISSUES
                    + "&startAt=" + startAt
                    + "&expand=changelog";

            String response = httpClient.get(endpoint, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode issues = root.path("issues");

            if (!issues.isArray() || issues.isEmpty()) {
                break;
            }

            for (JsonNode issueNode : issues) {
                workItems.add(JiraMappers.toWorkItem(issueNode, jsonParser, projectKey));
            }

            if (issues.size() < MAX_RESULTS_ISSUES) {
                break;
            }
            startAt += MAX_RESULTS_ISSUES;
        }

        log.debug("Fetched {} work items from Jira for project {} since {}", workItems.size(), projectKey, since);
        return workItems;
    }

    private HttpHeaders createAuthHeaders(String token) {
        String[] parts = token.split(":", 2);
        if (parts.length == 2) {
            return HeaderFactories.jiraAuth(parts[0], parts[1]);
        }
        return HeaderFactories.jiraAuth("", token);
    }

    private String buildWorkItemJql(String projectKey, Instant since, Map<String, Object> options) {
        StringBuilder jql = new StringBuilder();
        jql.append("project = \"").append(projectKey).append("\"");

        if (since != null) {
            String sinceFormatted = JIRA_DATE_FORMATTER.format(since);
            jql.append(" AND updated >= \"").append(sinceFormatted).append("\"");
        }

        if (options != null && options.containsKey("additionalJql")) {
            jql.append(" AND ").append(options.get("additionalJql"));
        }

        jql.append(" ORDER BY updated ASC");
        return jql.toString();
    }

    private String extractToken(Map<String, String> credentials) {
        if (credentials == null) {
            return "";
        }
        String email = credentials.getOrDefault("email", "");
        String apiToken = credentials.getOrDefault("token", credentials.getOrDefault("apiToken", ""));
        if (StringUtils.isNotBlank(email) && StringUtils.isNotBlank(apiToken)) {
            return email + ":" + apiToken;
        }
        return credentials.getOrDefault("token", "");
    }

    private static String encodeParam(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}