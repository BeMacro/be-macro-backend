package com.bemacro.specification.infrastructure.adapter.board.jira;

import com.bemacro.http.engine.FetchContext;
import com.bemacro.http.engine.FetchPolicy;
import com.bemacro.http.engine.PaginationType;
import com.bemacro.http.client.HeaderFactories;
import com.bemacro.specification.presentation.dto.board.Board;
import com.bemacro.specification.presentation.dto.board.Project;
import com.bemacro.specification.presentation.dto.board.Sprint;

/**
 * FetchPolicy factories for Jira API endpoints that use the IntegrationEngine.
 *
 * <p>Note: Jira uses startAt-based offset pagination. The engine's OFFSET mode
 * appends $skip, so these policies include startAt in the URL template and use
 * PAGE type with per-page size matching. Work item fetching (JQL search) uses
 * manual pagination in JiraService due to the startAt parameter specifics.
 */
public final class JiraPolicies {

    private static final int DEFAULT_PAGE_SIZE = 50;

    private JiraPolicies() {
    }

    public static FetchPolicy<Project> projects(String baseUrl) {
        String url = JiraEndpoint.PROJECTS.toUrl(baseUrl) + "?maxResults=" + DEFAULT_PAGE_SIZE;
        return new FetchPolicy<>(
                context -> url,
                PaginationType.OFFSET,
                DEFAULT_PAGE_SIZE,
                "values",
                context -> createJiraHeaders(context.token()),
                (node, context) -> JiraMappers.toProject(node, context.jsonParser()),
                null,
                null
        );
    }

    public static FetchPolicy<Board> boards(String baseUrl) {
        String url = JiraEndpoint.BOARDS.toUrl(baseUrl) + "?maxResults=" + DEFAULT_PAGE_SIZE;
        return new FetchPolicy<>(
                context -> url,
                PaginationType.OFFSET,
                DEFAULT_PAGE_SIZE,
                "values",
                context -> createJiraHeaders(context.token()),
                (node, context) -> JiraMappers.toBoard(node, context.jsonParser()),
                null,
                null
        );
    }

    public static FetchPolicy<Sprint> sprints(String baseUrl, String boardId) {
        String url = JiraEndpoint.BOARD_SPRINTS.toUrl(baseUrl, boardId) + "?maxResults=" + DEFAULT_PAGE_SIZE;
        return new FetchPolicy<>(
                context -> url,
                PaginationType.OFFSET,
                DEFAULT_PAGE_SIZE,
                "values",
                context -> createJiraHeaders(context.token()),
                (node, context) -> JiraMappers.toSprint(node, context.jsonParser(), boardId),
                null,
                null
        );
    }

    private static org.springframework.http.HttpHeaders createJiraHeaders(String token) {
        String[] parts = token.split(":", 2);
        if (parts.length == 2) {
            return HeaderFactories.jiraAuth(parts[0], parts[1]);
        }
        return HeaderFactories.jiraAuth("", token);
    }
}