package com.bemacro.integration.gitlab.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.adapter.IntegrationSourceCodeManagementAdapter;
import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.core.model.TokenValidationResponse;
import com.bemacro.integration.gitlab.application.handler.ConnectionHandler;
import com.bemacro.integration.gitlab.application.handler.GroupHandler;
import com.bemacro.integration.gitlab.application.handler.ProjectHandler;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * GitLab integration service.
 * Implements base + SCM adapter. Registered as "gitlab".
 */
@Service("gitlab")
@RequiredArgsConstructor
@Slf4j
public class GitLabService implements IntegrationAdapter, IntegrationSourceCodeManagementAdapter {

    private final ConnectionHandler connectionHandler;
    private final GroupHandler groupHandler;
    private final ProjectHandler projectHandler;
    private final com.bemacro.integration.core.http.IntegrationHttpClient httpClient;
    private final com.bemacro.integration.core.parser.JsonResponseParser jsonParser;

    @Override
    @CircuitBreaker(name = "gitlab", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing GitLab connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    @Override
    public List<OrganizationResponse> listOrganizations(String token) {
        var validation = validateToken(token);
        if (!validation.valid()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid token");
        }
        return groupHandler.listGroups(token, validation.username(), validation.username());
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal) {
        return projectHandler.listProjects(token, organization, isPersonal);
    }

    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        return projectHandler.listAccessibleProjects(token);
    }

    @Override
    public List<CommitResponse> fetchCommits(String token, String owner, String repo, Instant since, Instant until) {
        // TODO: implement GitLab commit fetch
        return new ArrayList<>();
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        // TODO: implement GitLab MR fetch
        return new ArrayList<>();
    }

    public List<RepositoryResponse> listProjects(String token, String groupId, boolean isPersonal) {
        return projectHandler.listProjects(token, groupId, isPersonal);
    }

    /** Alias for listOrganizations (GitLab "groups"). */
    public List<OrganizationResponse> listGroups(String token) {
        return listOrganizations(token);
    }

    /** Alias for listAccessibleRepositories. */
    public List<RepositoryResponse> listAccessibleProjects(String token) {
        return listAccessibleRepositories(token);
    }

    /**
     * Searches all accessible projects.
     * @param token GitLab access token
     * @param query Search query
     * @return List of matching projects
     */
    public List<RepositoryResponse> searchAccessibleProjects(String token, String query) {
        return projectHandler.searchAccessibleProjects(token, query);
    }

    /**
     * Verifies if the token has access to a project specified by URL.
     * @param token GitLab access token
     * @param repositoryUrl Project URL (e.g., https://gitlab.com/group/project)
     * @return Verification response with project details if accessible
     */
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        return projectHandler.verifyRepository(token, repositoryUrl);
    }

    public TokenValidationResponse validateToken(String token) {
        try {
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.set("PRIVATE-TOKEN", token);
            String url = com.bemacro.integration.gitlab.domain.GitLabEndpoint.USER.toUrl(null);

            String response = httpClient.get(url, headers);
            com.fasterxml.jackson.databind.JsonNode root = jsonParser.parse(response);

            return TokenValidationResponse.success(
                    root.get("username").asText(),
                    root.get("name").asText(),
                    jsonParser.getString(root, "email"), // Might be null
                    jsonParser.getString(root, "avatar_url"));
        } catch (Exception e) {
            log.error("Token validation failed", e);
            return TokenValidationResponse.failure(e.getMessage());
        }
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("GitLab circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "GitLab service is temporarily unavailable");
    }
}
