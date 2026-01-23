package com.bemacro.integration.github.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.core.model.TokenValidationResponse;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.bemacro.integration.github.application.handler.ConnectionHandler;
import com.bemacro.integration.github.application.handler.OrganizationHandler;
import com.bemacro.integration.github.application.handler.RepositoryHandler;
import com.bemacro.integration.github.domain.GitHubEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * GitHub integration service.
 * Registered as "github" for IntegrationAdapterRegistry.
 */
@Service("github")
@RequiredArgsConstructor
@Slf4j
public class GitHubService implements IntegrationAdapter {

    private final ConnectionHandler connectionHandler;
    private final OrganizationHandler organizationHandler;
    private final RepositoryHandler repositoryHandler;
    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    @Override
    @CircuitBreaker(name = "github", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing GitHub connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    public List<OrganizationResponse> listOrganizations(String token) {
        var validation = validateToken(token);
        if (!validation.valid()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid token");
        }
        return organizationHandler.listOrganizations(token, validation.username());
    }

    public List<RepositoryResponse> listRepositories(String token, String orgId, boolean isPersonal) {
        return repositoryHandler.listRepositories(token, orgId, isPersonal);
    }

    /**
     * Search repositories within an organization or user account.
     * @param token GitHub access token
     * @param orgOrUsername Organization or username
     * @param query Search query (can be partial repo name)
     * @param isPersonal True if searching user's personal repos
     * @return List of matching repositories (max 100)
     */
    public List<RepositoryResponse> searchRepositories(String token, String orgOrUsername, String query, boolean isPersonal) {
        if (isPersonal) {
            return repositoryHandler.searchUserRepositories(token, orgOrUsername, query);
        }
        return repositoryHandler.searchRepositories(token, orgOrUsername, query);
    }

    /**
     * Lists all repositories accessible to the authenticated user.
     * This includes owned repos, collaborator repos, and org member repos.
     * @param token GitHub access token
     * @return List of accessible repositories (max 100, sorted alphabetically)
     */
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        return repositoryHandler.listAccessibleRepositories(token);
    }

    /**
     * Lists ALL repositories accessible to the authenticated user.
     * Fetches all pages using pagination.
     * @param token GitHub access token
     * @return Complete list of accessible repositories
     */
    public List<RepositoryResponse> listAllAccessibleRepositories(String token) {
        return repositoryHandler.listAllAccessibleRepositories(token);
    }

    /**
     * Searches all accessible repositories.
     * @param token GitHub access token
     * @param query Search query
     * @return List of matching repositories
     */
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        return repositoryHandler.searchAccessibleRepositories(token, query);
    }

    /**
     * Verifies if the token has access to a repository specified by URL.
     * @param token GitHub access token
     * @param repositoryUrl Repository URL (e.g., https://github.com/owner/repo)
     * @return Verification response with repo details if accessible
     */
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        return repositoryHandler.verifyRepository(token, repositoryUrl);
    }

    /**
     * Lists commits for a repository within a date range.
     * @param token GitHub access token
     * @param owner Repository owner
     * @param repo Repository name
     * @param since Start date (optional)
     * @param until End date (optional)
     * @return List of commits
     */
    public List<CommitResponse> listCommits(String token, String owner, String repo, 
            java.time.Instant since, java.time.Instant until) {
        return repositoryHandler.listCommits(token, owner, repo, since, until);
    }

    /**
     * Lists pull requests for a repository.
     * @param token GitHub access token
     * @param owner Repository owner
     * @param repo Repository name
     * @param state PR state filter (open, closed, all)
     * @return List of pull requests
     */
    public List<PullRequestResponse> listPullRequests(String token, String owner, String repo, String state) {
        return repositoryHandler.listPullRequests(token, owner, repo, state);
    }

    public TokenValidationResponse validateToken(String token) {
        try {
            // Validate token by fetching current user
            // Assuming SaaS GitHub for now if no URL provided, or we should support
            // enterprise later
            String url = GitHubEndpoint.USER.toUrl(null);

            String response = httpClient.get(url, token);
            JsonNode root = jsonParser.parse(response);

            return TokenValidationResponse.success(
                    jsonParser.getString(root, "login"),
                    jsonParser.getString(root, "name"),
                    jsonParser.getString(root, "email"), // Might be null if private
                    jsonParser.getString(root, "avatar_url"));
        } catch (Exception e) {
            log.error("Token validation failed", e);
            return TokenValidationResponse.failure(e.getMessage());
        }
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("GitHub circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "GitHub service is temporarily unavailable");
    }
}
