package com.bemacro.integration.gitlab.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * GitLab API endpoints.
 * 
 * Uses PRIVATE-TOKEN header for authentication.
 * @see <a href="https://docs.gitlab.com/ee/api/">GitLab API docs</a>
 */
@Getter
@RequiredArgsConstructor
public enum GitLabEndpoint {

    // User
    USER("/api/v4/user"),

    // Groups (Organizations)
    GROUPS("/api/v4/groups"),
    GROUP_PROJECTS("/api/v4/groups/{groupId}/projects"),
    USER_PROJECTS("/api/v4/users/{userId}/projects"),

    // Accessible Projects (all projects user is member of)
    ACCESSIBLE_PROJECTS("/api/v4/projects"),

    // Single Project (for verification)
    PROJECT("/api/v4/projects/{projectId}"),

    // Merge Requests
    MERGE_REQUESTS("/api/v4/projects/{projectId}/merge_requests"),
    MERGE_REQUEST("/api/v4/projects/{projectId}/merge_requests/{iid}"),
    MERGE_REQUEST_APPROVALS("/api/v4/projects/{projectId}/merge_requests/{iid}/approvals");

    private static final String DEFAULT_BASE_URL = "https://gitlab.com";

    private final String path;

    public String toUrl(String baseUrl) {
        String base = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    /**
     * Build URL with project ID.
     */
    public String toUrl(String baseUrl, String projectId) {
        return toUrl(baseUrl).replace("{projectId}", projectId);
    }

    /**
     * Build URL with project ID and MR IID.
     */
    public String toUrl(String baseUrl, String projectId, int iid) {
        return toUrl(baseUrl, projectId).replace("{iid}", String.valueOf(iid));
    }
}
