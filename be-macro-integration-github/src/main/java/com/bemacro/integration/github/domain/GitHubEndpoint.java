package com.bemacro.integration.github.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * GitHub API endpoints.
 */
@Getter
@RequiredArgsConstructor
public enum GitHubEndpoint {

    USER("/user");

    private static final String DEFAULT_BASE_URL = "https://api.github.com";

    private final String path;

    public String toUrl(String baseUrl) {
        String base = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }
}
