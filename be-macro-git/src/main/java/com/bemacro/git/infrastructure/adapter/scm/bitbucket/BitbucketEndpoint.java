package com.bemacro.git.infrastructure.adapter.scm.bitbucket;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;

@Getter
@RequiredArgsConstructor
public enum BitbucketEndpoint {

    USER("/2.0/user"),
    WORKSPACES("/2.0/workspaces"),
    WORKSPACE_REPOS("/2.0/repositories/{workspace}"),
    REPO("/2.0/repositories/{workspace}/{repo_slug}"),
    PULL_REQUESTS("/2.0/repositories/{workspace}/{repo_slug}/pullrequests"),
    PULL_REQUEST("/2.0/repositories/{workspace}/{repo_slug}/pullrequests/{pullrequest_id}"),
    PULL_REQUEST_ACTIVITY("/2.0/repositories/{workspace}/{repo_slug}/pullrequests/{pullrequest_id}/activity"),
    PULL_REQUEST_DIFFSTAT("/2.0/repositories/{workspace}/{repo_slug}/pullrequests/{pullrequest_id}/diffstat");

    private static final String DEFAULT_BASE_URL = "https://api.bitbucket.org";
    private final String path;

    public String toUrl(String baseUrl) {
        String base = StringUtils.isBlank(baseUrl) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    public String toUrl(String baseUrl, String workspace, String repoSlug) {
        return toUrl(baseUrl)
                .replace("{workspace}", workspace)
                .replace("{repo_slug}", repoSlug);
    }

    public String toUrl(String baseUrl, String workspace, String repoSlug, int prId) {
        return toUrl(baseUrl, workspace, repoSlug)
                .replace("{pullrequest_id}", String.valueOf(prId));
    }
}