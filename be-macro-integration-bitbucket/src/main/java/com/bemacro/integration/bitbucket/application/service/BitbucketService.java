package com.bemacro.integration.bitbucket.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.adapter.IntegrationSourceCodeManagementAdapter;
import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.bitbucket.application.handler.ConnectionHandler;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Bitbucket integration service.
 * Implements base + SCM adapter. Registered as "bitbucket".
 */
@Service("bitbucket")
@RequiredArgsConstructor
@Slf4j
public class BitbucketService implements IntegrationAdapter, IntegrationSourceCodeManagementAdapter {

    private final ConnectionHandler connectionHandler;
    private final com.bemacro.integration.bitbucket.application.handler.WorkspaceHandler workspaceHandler;
    private final com.bemacro.integration.bitbucket.application.handler.RepositoryListHandler repositoryHandler;
    private final com.bemacro.integration.core.http.IntegrationHttpClient httpClient;
    private final com.bemacro.integration.core.parser.JsonResponseParser jsonParser;

    @Override
    @CircuitBreaker(name = "bitbucket", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Bitbucket connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    @Override
    public List<OrganizationResponse> listOrganizations(String token) {
        var validation = validateToken(token);
        if (!validation.valid()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid token");
        }
        return workspaceHandler.listWorkspaces(token);
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal) {
        return repositoryHandler.listRepositories(token, organization);
    }

    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        return new ArrayList<>(); // Bitbucket requires workspace; use listOrganizations then listRepositories per org
    }

    @Override
    public List<CommitResponse> fetchCommits(String token, String owner, String repo, Instant since, Instant until) {
        return new ArrayList<>(); // TODO: implement
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        return new ArrayList<>(); // TODO: implement
    }

    public List<OrganizationResponse> listWorkspaces(String token) {
        return listOrganizations(token);
    }

    @Override
    public List<RepositoryResponse> searchRepositories(String token, String orgId, String query, boolean isPersonal) {
        return listRepositories(token, orgId, isPersonal);
    }

    @Override
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        return new ArrayList<>();
    }

    @Override
    public com.bemacro.integration.core.model.RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        return repositoryHandler.verifyRepository(token, repositoryUrl);
    }

    public com.bemacro.integration.core.model.TokenValidationResponse validateToken(String token) {
        try {
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("Authorization", "Bearer " + token);
            String url = com.bemacro.integration.bitbucket.domain.BitbucketEndpoint.USER.toUrl(null);

            String response = httpClient.get(url, headers);
            com.fasterxml.jackson.databind.JsonNode root = jsonParser.parse(response);

            return com.bemacro.integration.core.model.TokenValidationResponse.success(
                    jsonParser.getString(root, "username"), // Deprecated but often present, or use display_name
                    jsonParser.getString(root, "display_name"),
                    null, // Email usually separate endpoint
                    jsonParser.getString(root.path("links").path("avatar"), "href"));
        } catch (Exception e) {
            log.error("Token validation failed", e);
            return com.bemacro.integration.core.model.TokenValidationResponse.failure(e.getMessage());
        }
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("Bitbucket circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Bitbucket service is temporarily unavailable");
    }
}
