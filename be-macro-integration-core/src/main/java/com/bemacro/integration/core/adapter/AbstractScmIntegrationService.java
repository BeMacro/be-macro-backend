package com.bemacro.integration.core.adapter;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.core.model.TokenValidationResponse;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Abstract base class for SCM (Source Code Management) integration services.
 * Provides common implementations for token validation, organization listing,
 * and client-side repository search.
 * <p>
 * Subclasses must implement platform-specific methods for:
 * <ul>
 *   <li>Authentication header creation</li>
 *   <li>User endpoint URL</li>
 *   <li>Token validation response parsing</li>
 *   <li>Connection handler delegation</li>
 * </ul>
 *
 * @author be-macro team
 */
@Slf4j
public abstract class AbstractScmIntegrationService implements IntegrationSourceCodeManagementAdapter {

    protected final IntegrationHttpClient httpClient;
    protected final JsonResponseParser jsonParser;

    protected AbstractScmIntegrationService(IntegrationHttpClient httpClient, JsonResponseParser jsonParser) {
        this.httpClient = httpClient;
        this.jsonParser = jsonParser;
    }

    // ==================== TEMPLATE METHODS ====================

    /**
     * Validates the token by fetching the current user from the platform.
     * Uses template method pattern - subclasses provide platform-specific details.
     */
    public TokenValidationResponse validateToken(String token) {
        try {
            HttpHeaders headers = createAuthHeaders(token);
            String url = getUserEndpoint();
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            return parseTokenValidationResponse(root);
        } catch (Exception e) {
            log.error("Token validation failed for {}", getPlatformName(), e);
            return TokenValidationResponse.failure(e.getMessage());
        }
    }

    /**
     * Lists organizations with token validation check.
     * Common pattern: validate token, then delegate to platform-specific handler.
     */
    @Override
    public List<OrganizationResponse> listOrganizations(String token) {
        TokenValidationResponse validation = validateToken(token);
        if (!validation.valid()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid token");
        }
        return doListOrganizations(token, validation);
    }

    /**
     * Lists all accessible repositories across all organizations.
     * Default implementation iterates through organizations.
     * Subclasses can override for platform-specific optimizations.
     */
    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        List<RepositoryResponse> allRepos = new ArrayList<>();
        try {
            List<OrganizationResponse> organizations = listOrganizations(token);
            for (OrganizationResponse org : organizations) {
                try {
                    allRepos.addAll(listRepositories(token, org.id(), false));
                } catch (Exception e) {
                    log.warn("Failed to fetch repositories for {} organization {}",
                            getPlatformName(), org.id(), e);
                }
            }
        } catch (Exception e) {
            log.error("Failed to list accessible repositories for {}", getPlatformName(), e);
        }
        return allRepos;
    }

    /**
     * Searches all accessible repositories with client-side filtering.
     * Default implementation for platforms without global search API.
     * Subclasses can override for platforms with native search support.
     */
    @Override
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        List<RepositoryResponse> allRepos = listAccessibleRepositories(token);
        if (query == null || query.isBlank()) {
            return allRepos;
        }
        String lowerQuery = query.toLowerCase();
        return allRepos.stream()
                .filter(repo -> matchesSearchQuery(repo, lowerQuery))
                .collect(Collectors.toList());
    }

    /**
     * Common fallback handler for circuit breaker.
     * Logs the error and throws a standardized exception.
     */
    protected TestConnectionResponse handleTestConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("{} circuit breaker triggered", getPlatformName(), t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                getPlatformName() + " service is temporarily unavailable");
    }

    // ==================== HELPER METHODS ====================

    /**
     * Matches a repository against a search query.
     * Checks name and fullName fields.
     */
    protected boolean matchesSearchQuery(RepositoryResponse repo, String lowerQuery) {
        return (repo.name() != null && repo.name().toLowerCase().contains(lowerQuery)) ||
               (repo.fullName() != null && repo.fullName().toLowerCase().contains(lowerQuery));
    }

    // ==================== ABSTRACT METHODS ====================

    /**
     * Returns the platform name for logging purposes.
     * Example: "GitHub", "GitLab", "Bitbucket", "Azure DevOps"
     */
    protected abstract String getPlatformName();

    /**
     * Creates platform-specific authentication headers.
     * Examples:
     * - GitHub: Bearer token
     * - GitLab: PRIVATE-TOKEN header
     * - Azure: Basic auth with base64
     */
    protected abstract HttpHeaders createAuthHeaders(String token);

    /**
     * Returns the user endpoint URL for token validation.
     * Examples:
     * - GitHub: https://api.github.com/user
     * - GitLab: https://gitlab.com/api/v4/user
     */
    protected abstract String getUserEndpoint();

    /**
     * Parses the user response to extract token validation info.
     * Platform-specific field extraction.
     */
    protected abstract TokenValidationResponse parseTokenValidationResponse(JsonNode root);

    /**
     * Platform-specific organization listing.
     * Called after token validation.
     */
    protected abstract List<OrganizationResponse> doListOrganizations(String token, TokenValidationResponse validation);
}
