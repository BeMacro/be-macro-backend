package com.bemacro.integration.azure.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Azure DevOps API endpoints.
 */
@Getter
@RequiredArgsConstructor
public enum AzureDevOpsEndpoint {

    // Profile
    PROFILE("/_apis/profile/profiles/me?api-version=7.1"),

    // Organizations (via accounts API)
    ACCOUNTS("/_apis/accounts?api-version=7.1"),

    // Projects
    PROJECTS("/{organization}/_apis/projects?api-version=7.1"),

    // Repositories
    REPOSITORIES("/{organization}/{project}/_apis/git/repositories?api-version=7.1"),

    // Single Repository (for verification)
    REPO("/{organization}/{project}/_apis/git/repositories/{repositoryName}?api-version=7.1"),

    // Pull Requests
    PULL_REQUESTS("/{organization}/{project}/_apis/git/repositories/{repositoryId}/pullrequests"),
    PULL_REQUEST("/{organization}/{project}/_apis/git/pullrequests/{pullRequestId}"),
    PULL_REQUEST_REVIEWERS("/{organization}/{project}/_apis/git/pullrequests/{pullRequestId}/reviewers"),
    PULL_REQUEST_THREADS("/{organization}/{project}/_apis/git/pullrequests/{pullRequestId}/threads"),

    // Boards (Agile)
    BOARDS("/{organization}/{project}/_apis/work/boards?api-version=7.1"),
    BOARD("/{organization}/{project}/_apis/work/boards/{boardId}?api-version=7.1"),
    BOARD_COLUMNS("/{organization}/{project}/_apis/work/boards/{boardId}/columns?api-version=7.1"),

    // Work Items (Agile)
    WORK_ITEM("/{organization}/{project}/_apis/wit/workitems/{workItemId}?api-version=7.1"),
    WORK_ITEMS_BATCH("/{organization}/{project}/_apis/wit/workitemsbatch?api-version=7.1"),
    WORK_ITEM_TYPES("/{organization}/{project}/_apis/wit/workitemtypes?api-version=7.1"),
    WIQL("/{organization}/{project}/_apis/wit/wiql?api-version=7.1"),

    // Sprints/Iterations (Agile)
    ITERATIONS("/{organization}/{project}/_apis/work/teamsettings/iterations?api-version=7.1"),
    ITERATION("/{organization}/{project}/_apis/work/teamsettings/iterations/{iterationId}?api-version=7.1"),
    ITERATION_WORK_ITEMS(
            "/{organization}/{project}/_apis/work/teamsettings/iterations/{iterationId}/workitems?api-version=7.1");

    private static final String DEFAULT_BASE_URL = "https://dev.azure.com";
    private static final String PROFILE_BASE_URL = "https://app.vssps.visualstudio.com";

    private final String path;

    public String toUrl(String baseUrl) {
        // Profile API uses different base URL
        if (this == PROFILE) {
            return PROFILE_BASE_URL + path;
        }

        String base = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    /**
     * Build URL with organization, project, and repository.
     */
    public String toUrl(String baseUrl, String organization, String project, String repositoryId) {
        return toUrl(baseUrl)
                .replace("{organization}", organization)
                .replace("{project}", project)
                .replace("{repositoryId}", repositoryId);
    }

    /**
     * Build URL with PR ID.
     */
    public String toUrl(String baseUrl, String organization, String project, int pullRequestId) {
        return toUrl(baseUrl)
                .replace("{organization}", organization)
                .replace("{project}", project)
                .replace("{pullRequestId}", String.valueOf(pullRequestId));
    }
}
