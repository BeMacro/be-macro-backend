package com.bemacro.git.infrastructure.adapter.scm.github;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;

@Getter
@RequiredArgsConstructor
public enum GitHubEndpoint {

    USER("/user"),
    USER_ORGS("/user/orgs"),
    ORG_REPOS("/orgs/{org}/repos"),
    USER_REPOS("/users/{username}/repos"),
    AUTHENTICATED_USER_REPOS("/user/repos"),
    REPO("/repos/{owner}/{repo}"),
    SEARCH_REPOS("/search/repositories"),
    PULL_REQUESTS("/repos/{owner}/{repo}/pulls"),
    PULL_REQUEST("/repos/{owner}/{repo}/pulls/{number}"),
    PULL_REQUEST_REVIEWS("/repos/{owner}/{repo}/pulls/{number}/reviews"),
    PULL_REQUEST_COMMITS("/repos/{owner}/{repo}/pulls/{number}/commits"),
    PULL_REQUEST_FILES("/repos/{owner}/{repo}/pulls/{number}/files");

    private static final String DEFAULT_BASE_URL = "https://api.github.com";
    private final String path;

    public String toUrl(String baseUrl) {
        String base = StringUtils.isBlank(baseUrl) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }

    public String toUrl(String baseUrl, String owner, String repo) {
        return toUrl(baseUrl)
                .replace("{owner}", owner)
                .replace("{repo}", repo);
    }

    public String toUrl(String baseUrl, String owner, String repo, int number) {
        return toUrl(baseUrl, owner, repo)
                .replace("{number}", String.valueOf(number));
    }
}