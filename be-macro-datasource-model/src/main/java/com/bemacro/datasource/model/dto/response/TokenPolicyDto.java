package com.bemacro.datasource.model.dto.response;

import lombok.Builder;
import lombok.Value;

import java.util.List;

/**
 * Token policy for a datasource type: required scopes and token creation URL.
 * Used to build "How to get this" links so the user is directed to the right page
 * with the right permissions (where the platform supports it, e.g. GitHub).
 * <p>
 * When the user provides an instance URL (e.g. self-hosted GitLab), the UI can build
 * the token link as: normalizeBaseUrl(instanceUrl) + tokenCreationPathSuffix.
 * If no instance URL is given, use tokenCreationUrl (cloud default).
 * <p>
 * Changing permissions is done in one place per SCM type (see IntegrationPolicyService).
 */
@Value
@Builder
public class TokenPolicyDto {
    /** Required scope/permission names (e.g. "repo", "read:org" for GitHub). */
    List<String> requiredScopes;
    /** URL to the token creation or documentation page (cloud default). */
    String tokenCreationUrl;
    /**
     * Path suffix to append to a custom instance base URL for self-hosted (e.g. "/-/profile/personal_access_tokens" for GitLab).
     * When present and the user has entered a datasource URL, final link = baseUrl + suffix.
     */
    String tokenCreationPathSuffix;
    /** Query param name for scopes if the platform supports it (e.g. "scopes" for GitHub). Null if not supported. */
    String scopeParam;
    /** Optional default description for the token (e.g. "BeMacro connection"). */
    String defaultDescription;
}
