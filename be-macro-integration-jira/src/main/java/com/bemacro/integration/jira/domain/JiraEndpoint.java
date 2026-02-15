package com.bemacro.integration.jira.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Jira API endpoints.
 */
@Getter
@RequiredArgsConstructor
public enum JiraEndpoint {

    // Core API
    MYSELF("/rest/api/3/myself"),
    PROJECTS("/rest/api/3/project"),
    PROJECT_SEARCH("/rest/api/3/project/search"),
    SEARCH("/rest/api/3/search/jql"), // JQL search (migrated from /search)
    
    // Agile API
    BOARDS("/rest/agile/1.0/board"),
    BOARD("/rest/agile/1.0/board/{boardId}"),
    BOARD_CONFIGURATION("/rest/agile/1.0/board/{boardId}/configuration"),
    BOARD_SPRINTS("/rest/agile/1.0/board/{boardId}/sprint"),
    BOARD_ISSUES("/rest/agile/1.0/board/{boardId}/issue"),
    SPRINT("/rest/agile/1.0/sprint/{sprintId}"),
    SPRINT_ISSUES("/rest/agile/1.0/sprint/{sprintId}/issue");

    private final String path;

    /**
     * Builds full API URL for Jira Cloud or Server.
     * Normalizes base: trims, strips trailing slash, ensures scheme (defaults to https for Jira Cloud).
     */
    public String toUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("Jira base URL is required");
        }
        String base = baseUrl.trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (!base.startsWith("http://") && !base.startsWith("https://")) {
            base = "https://" + base;
        }
        return base + path;
    }
}
