package com.bemacro.integration.azure.scm.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.azure.scm.application.handler.ConnectionHandler;
import com.bemacro.integration.azure.scm.application.handler.OrganizationHandler;
import com.bemacro.integration.azure.scm.application.handler.RepositoryListHandler;
import com.bemacro.integration.core.adapter.IntegrationSourceCodeManagementAdapter;
import com.bemacro.integration.core.model.CommitResponse;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.core.model.TokenValidationResponse;
import com.bemacro.integration.azure.scm.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.core.http.IntegrationHttpClient;
import com.bemacro.integration.core.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Azure DevOps SCM integration: repos, organizations, test connection, verify repository.
 * Registered as "azure" for {@link IntegrationSourceCodeManagementAdapter} map.
 */
@Service("azure")
@RequiredArgsConstructor
@Slf4j
public class AzureDevOpsScmService implements IntegrationSourceCodeManagementAdapter {

    private final ConnectionHandler connectionHandler;
    private final OrganizationHandler organizationHandler;
    private final RepositoryListHandler repositoryHandler;
    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;

    @Override
    @CircuitBreaker(name = "azure", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Azure DevOps connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    @Override
    public List<OrganizationResponse> listOrganizations(String token) {
        var validation = validateToken(token);
        if (!validation.valid()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid token");
        }
        return organizationHandler.listOrganizations(token, validation.username());
    }

    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        return new ArrayList<>();
    }

    @Override
    public List<CommitResponse> fetchCommits(String token, String owner, String repo, Instant since, Instant until) {
        return new ArrayList<>();
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        return new ArrayList<>();
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal) {
        List<RepositoryResponse> allRepos = new ArrayList<>();
        var projects = repositoryHandler.listProjects(token, organization);
        for (var project : projects) {
            try {
                allRepos.addAll(repositoryHandler.listRepositories(token, organization, project.name()));
            } catch (Exception e) {
                log.warn("Failed to fetch repositories for project {} in organization {}", project.name(), organization, e);
            }
        }
        return allRepos;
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
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        return repositoryHandler.verifyRepository(token, repositoryUrl);
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("Azure DevOps circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Azure DevOps service is temporarily unavailable");
    }

    private TokenValidationResponse validateToken(String token) {
        try {
            HttpHeaders headers = new HttpHeaders();
            String encodedToken = java.util.Base64.getEncoder().encodeToString(("" + ":" + token).getBytes());
            headers.set("Authorization", "Basic " + encodedToken);
            String url = AzureDevOpsEndpoint.PROFILE.toUrl(null);
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            return TokenValidationResponse.success(
                    jsonParser.getString(root, "id"),
                    jsonParser.getString(root, "displayName"),
                    jsonParser.getString(root, "emailAddress"),
                    null
            );
        } catch (Exception e) {
            log.error("Token validation failed", e);
            return TokenValidationResponse.failure(e.getMessage());
        }
    }
}
