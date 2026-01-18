package com.bemacro.integration.bitbucket.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Bitbucket API endpoints.
 */
@Getter
@RequiredArgsConstructor
public enum BitbucketEndpoint {

    USER("/2.0/user");

    private static final String DEFAULT_BASE_URL = "https://api.bitbucket.org";

    private final String path;

    public String toUrl(String baseUrl) {
        String base = (baseUrl == null || baseUrl.isBlank()) ? DEFAULT_BASE_URL : baseUrl;
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + path;
    }
}
