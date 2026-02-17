package com.bemacro.integration.github.application.service;

import com.bemacro.integration.core.application.service.AbstractScmIntegrationService;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.presentation.model.TokenValidationResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.github.application.handler.ConnectionHandler;
import com.bemacro.integration.github.application.handler.OrganizationHandler;
import com.bemacro.integration.github.application.handler.PullRequestHandler;
import com.bemacro.integration.github.application.handler.RepositoryHandler;
import com.bemacro.integration.github.domain.GitHubEndpoint;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * GitHub integration service.
 * Extends AbstractScmIntegrationService for common SCM patterns.
 * Registered as "github" for IntegrationAdapterRegistry and SCM adapter map.
 */
@Service("github")
@Slf4j
public class GitHubService extends AbstractScmIntegrationService {

    private static final String PLATFORM_NAME = "GitHub";

    private final ConnectionHandler connectionHandler;
    private final OrganizationHandler organizationHandler;
    private final RepositoryHandler repositoryHandler;
    private final PullRequestHandler pullRequestHandler;

    public GitHubService(
            ConnectionHandler connectionHandler,
            OrganizationHandler organizationHandler,
            RepositoryHandler repositoryHandler,
            PullRequestHandler pullRequestHandler,
            IntegrationHttpClient httpClient,
            JsonResponseParser jsonParser) {
        super(httpClient, jsonParser);
        this.connectionHandler = connectionHandler;
        this.organizationHandler = organizationHandler;
        this.repositoryHandler = repositoryHandler;
        this.pullRequestHandler = pullRequestHandler;
    }

    // ==================== ABSTRACT METHOD IMPLEMENTATIONS ====================

    @Override
    protected String getPlatformName() {
        return PLATFORM_NAME;
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    @Override
    protected String getUserEndpoint() {
        return GitHubEndpoint.USER.toUrl(null);
    }

    @Override
    protected TokenValidationResponse parseTokenValidationResponse(JsonNode root) {
        return TokenValidationResponse.success(
                jsonParser.getString(root, "login"),
                jsonParser.getString(root, "name"),
                jsonParser.getString(root, "email"),
                jsonParser.getString(root, "avatar_url"));
    }

    @Override
    protected List<OrganizationResponse> doListOrganizations(String token, TokenValidationResponse validation) {
        return organizationHandler.listOrganizations(token, validation.username());
    }

    // ==================== INTERFACE IMPLEMENTATIONS ====================

    @Override
    @CircuitBreaker(name = "github", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing GitHub connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal) {
        return repositoryHandler.listRepositories(token, organization, isPersonal);
    }

    @Override
    public List<RepositoryResponse> searchRepositories(String token, String orgOrUsername, String query, boolean isPersonal) {
        if (isPersonal) {
            return repositoryHandler.searchUserRepositories(token, orgOrUsername, query);
        }
        return repositoryHandler.searchRepositories(token, orgOrUsername, query);
    }

    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        // GitHub has a more efficient API - override default implementation
        return repositoryHandler.listAllAccessibleRepositories(token);
    }

    @Override
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        // GitHub has native search support
        return repositoryHandler.searchAccessibleRepositories(token, query);
    }

    @Override
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        return repositoryHandler.verifyRepository(token, repositoryUrl);
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        return pullRequestHandler.listPullRequests(token, owner, repo, state);
    }

    // ==================== FALLBACK ====================

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        return handleTestConnectionFallback(request, t);
    }
}
