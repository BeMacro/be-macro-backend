package com.bemacro.datasource.model.dto.credentials;

import lombok.Data;

/**
 * Bitbucket Cloud credentials.
 * 
 * Supports two authentication methods:
 * 1. API Token (recommended) - Set 'token' field only
 * 2. App Password (deprecated Sept 2025) - Set 'username' and 'appPassword'
 * fields
 * 
 * @see <a href=
 *      "https://support.atlassian.com/bitbucket-cloud/docs/api-tokens/">Bitbucket
 *      API Tokens</a>
 */
@Data
public class BitbucketCredentials implements DatasourceCredentials {

    /**
     * Bitbucket API token (recommended).
     * Uses Bearer token authentication.
     * Create at: Personal settings → API tokens
     */
    private String token;

    /**
     * Bitbucket username.
     * Required only for legacy app password authentication.
     * 
     * @deprecated Use API token instead. App passwords will be removed June 2026.
     */
    @Deprecated(since = "2025-09", forRemoval = true)
    private String username;

    /**
     * Bitbucket app password.
     * Required only for legacy app password authentication.
     * 
     * @deprecated Use API token instead. App passwords will be removed June 2026.
     */
    @Deprecated(since = "2025-09", forRemoval = true)
    private String appPassword;

    /**
     * Check if API token authentication is configured.
     */
    public boolean hasToken() {
        return token != null && !token.isBlank();
    }

    /**
     * Check if app password authentication is configured.
     */
    public boolean hasAppPassword() {
        return username != null && !username.isBlank()
                && appPassword != null && !appPassword.isBlank();
    }

    /**
     * Validate that at least one authentication method is configured.
     */
    public boolean isValid() {
        return hasToken() || hasAppPassword();
    }
}
