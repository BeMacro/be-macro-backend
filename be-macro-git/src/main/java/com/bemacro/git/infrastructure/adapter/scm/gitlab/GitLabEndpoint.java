package com.bemacro.git.infrastructure.adapter.scm.gitlab;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;

@Getter
@RequiredArgsConstructor
public enum GitLabEndpoint {

    USER("/api/v4/user"),
    GROUPS("/api/v4/groups"),
    GROUP_PROJECTS("/api/v4/groups/{groupId}/projects"),
    USER_PROJECTS("/api/v4/users/{userId}/projects"),
    ACCESSIBLE_PROJECTS("/api/v4/projects"),
    PROJECT("/api/v4/projects/{projectId}"),
    MERGE_REQUESTS("/api/v4/projects/{projectId}/merge_requests"),
    MERGE_REQUEST("/api/v4/projects/{projectId}/merge_requests/{iid}"),
    MERGE_REQUEST_APPROVALS("/api/v4/projects/{projectId}/merge_requests/{iid}/approvals");

    private static final String DEFAULT_BASE_URL = "https://gitlab.com";
    private final String path;

    public String toUrl(String baseUrl) {
        String base = StringUtils.isBlank(baseUrl) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    public String toUrl(String baseUrl, String projectId) {
        return toUrl(baseUrl).replace("{projectId}", projectId);
    }

    public String toUrl(String baseUrl, String projectId, int iid) {
        return toUrl(baseUrl, projectId).replace("{iid}", String.valueOf(iid));
    }
}