package com.bemacro.integration.azure.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.azure.application.handler.ConnectionHandler;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Azure DevOps integration service.
 * Registered as "azure" for IntegrationAdapterRegistry.
 */
@Service("azure")
@RequiredArgsConstructor
@Slf4j
public class AzureDevOpsService implements IntegrationAdapter {

    private final ConnectionHandler connectionHandler;
    private final com.bemacro.integration.azure.application.handler.OrganizationHandler organizationHandler;
    private final com.bemacro.integration.azure.application.handler.RepositoryListHandler repositoryHandler;
    private final com.bemacro.integration.azure.application.handler.BoardHandler boardHandler;
    private final com.bemacro.integration.azure.application.handler.WorkItemHandler workItemHandler;
    private final com.bemacro.integration.azure.application.handler.SprintHandler sprintHandler;
    private final com.bemacro.integration.core.http.IntegrationHttpClient httpClient;
    private final com.bemacro.integration.core.parser.JsonResponseParser jsonParser;

    @Override
    @CircuitBreaker(name = "azure", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Azure DevOps connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    public java.util.List<com.bemacro.integration.core.model.OrganizationResponse> listOrganizations(String token) {
        var validation = validateToken(token);
        if (!validation.valid()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid token");
        }
        // Use username as externalId since it maps to ID in validateToken
        return organizationHandler.listOrganizations(token, validation.username());
    }

    /**
     * Lists repositories. For Azure, this accepts Organization as the 'orgId'.
     * 'isPersonal' is ignored as Azure is org-centric.
     * Iterates through all projects in the organization to fetch repositories.
     */
    public java.util.List<com.bemacro.integration.core.model.RepositoryResponse> listRepositories(String token,
            String organization, boolean isPersonal) {
        List<com.bemacro.integration.core.model.RepositoryResponse> allRepos = new ArrayList<>();

        // 1. Fetch Projects
        var projects = repositoryHandler.listProjects(token, organization);

        // 2. Fetch Repositories for each project
        for (var project : projects) {
            try {
                var projectRepos = repositoryHandler.listRepositories(token, organization, project.name());
                allRepos.addAll(projectRepos);
            } catch (Exception e) {
                log.warn("Failed to fetch repositories for project {} in organization {}", project.name(), organization,
                        e);
                // Continue with other projects
            }
        }

        return allRepos;
    }

    /**
     * Verifies if the token has access to a repository specified by URL.
     * @param token Azure DevOps PAT
     * @param repositoryUrl Repository URL (e.g., https://dev.azure.com/org/project/_git/repo)
     * @return Verification response with repo details if accessible
     */
    public com.bemacro.integration.core.model.RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        return repositoryHandler.verifyRepository(token, repositoryUrl);
    }

    // --- Agile Capabilities ---

    public java.util.List<com.bemacro.integration.azure.domain.AzureBoardDTO> listBoards(String token,
            String organization, String project) {
        return boardHandler.listBoards(token, organization, project);
    }

    public com.bemacro.integration.azure.domain.AzureBoardDTO getBoard(String token, String organization,
            String project, String boardId) {
        return boardHandler.getBoard(token, organization, project, boardId);
    }

    public java.util.List<com.bemacro.integration.azure.domain.AzureWorkItemDTO> queryWorkItems(String token,
            String organization, String project, String query) {
        return workItemHandler.queryWorkItems(token, organization, project, query);
    }

    public java.util.List<com.bemacro.integration.azure.domain.AzureIterationDTO> listIterations(String token,
            String organization, String project) {
        return sprintHandler.listIterations(token, organization, project);
    }

    public java.util.List<com.bemacro.integration.azure.domain.AzureWorkItemDTO> getIterationWorkItems(String token,
            String organization, String project, String iterationId) {
        return sprintHandler.getIterationWorkItems(token, organization, project, iterationId);
    }

    public com.bemacro.integration.core.model.TokenValidationResponse validateToken(String token) {
        try {
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            String encodedToken = java.util.Base64.getEncoder().encodeToString(("" + ":" + token).getBytes());
            headers.set("Authorization", "Basic " + encodedToken);

            // Use Profile API to validate and get user info
            String url = com.bemacro.integration.azure.domain.AzureDevOpsEndpoint.PROFILE.toUrl(null);

            String response = httpClient.get(url, headers);
            com.fasterxml.jackson.databind.JsonNode root = jsonParser.parse(response);

            return com.bemacro.integration.core.model.TokenValidationResponse.success(
                    jsonParser.getString(root, "id"),
                    jsonParser.getString(root, "displayName"),
                    jsonParser.getString(root, "emailAddress"), // Azure uses email as primary identifier often
                    null // Avatar requires extra call or processing
            );
        } catch (Exception e) {
            log.error("Token validation failed", e);
            return com.bemacro.integration.core.model.TokenValidationResponse.failure(e.getMessage());
        }
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("Azure DevOps circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Azure DevOps service is temporarily unavailable");
    }
}
