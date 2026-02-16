package com.bemacro.integration.azure.scm.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.azure.scm.application.handler.ConnectionHandler;
import com.bemacro.integration.azure.scm.application.handler.OrganizationHandler;
import com.bemacro.integration.azure.scm.application.handler.PullRequestHandler;
import com.bemacro.integration.azure.scm.application.handler.RepositoryListHandler;
import com.bemacro.integration.azure.scm.domain.AzureDevOpsPRDTO;
import com.bemacro.integration.core.model.PullRequestState;
import com.bemacro.integration.core.adapter.IntegrationSourceCodeManagementAdapter;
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

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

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
    private final PullRequestHandler pullRequestHandler;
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
        List<RepositoryResponse> allRepos = new ArrayList<>();
        try {
            // Get all organizations
            var validation = validateToken(token);
            if (!validation.valid()) {
                return allRepos;
            }
            List<OrganizationResponse> organizations = organizationHandler.listOrganizations(token, validation.username());

            // For each organization, get all repositories
            for (OrganizationResponse org : organizations) {
                try {
                    allRepos.addAll(listRepositories(token, org.id(), false));
                } catch (Exception e) {
                    log.warn("Failed to fetch repositories for organization {}", org.id(), e);
                }
            }
        } catch (Exception e) {
            log.error("Failed to list accessible repositories", e);
        }
        return allRepos;
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        // Azure DevOps: owner=organization, repo=project/repositoryId
        String organization = owner;
        String project;
        String repositoryId;

        if (repo.contains("/")) {
            String[] parts = repo.split("/", 2);
            project = parts[0];
            repositoryId = parts[1];
        } else {
            // Assume repo is both project and repository name
            project = repo;
            repositoryId = repo;
        }

        // Fetch pull requests
        List<AzureDevOpsPRDTO> pullRequests = pullRequestHandler.fetchPullRequests(
                organization, project, repositoryId, token, null);

        // Filter by state if specified
        if (state != null && !state.equalsIgnoreCase("all")) {
            String targetStatus = mapStateToAzureStatus(state);
            pullRequests = pullRequests.stream()
                    .filter(pr -> targetStatus.equalsIgnoreCase(pr.getStatus()))
                    .collect(Collectors.toList());
        }

        // Map to PullRequestResponse
        return pullRequests.stream()
                .map(this::mapToPullRequestResponse)
                .collect(Collectors.toList());
    }

    private String mapStateToAzureStatus(String state) {
        return switch (state.toLowerCase()) {
            case "open" -> "active";
            case "merged" -> "completed";
            case "closed" -> "abandoned";
            default -> "all";
        };
    }

    private PullRequestResponse mapToPullRequestResponse(AzureDevOpsPRDTO pr) {
        // Extract branch names from refs/heads/xxx format
        String sourceBranch = pr.getSourceRefName();
        String targetBranch = pr.getTargetRefName();
        if (sourceBranch != null && sourceBranch.startsWith("refs/heads/")) {
            sourceBranch = sourceBranch.substring("refs/heads/".length());
        }
        if (targetBranch != null && targetBranch.startsWith("refs/heads/")) {
            targetBranch = targetBranch.substring("refs/heads/".length());
        }

        return PullRequestResponse.builder()
                .externalId(String.valueOf(pr.getPullRequestId()))
                .number(pr.getPullRequestId())
                .title(pr.getTitle())
                .description(pr.getDescription())
                .authorName(pr.getCreatedByDisplayName())
                .authorEmail(pr.getCreatedByEmail())
                .sourceBranch(sourceBranch)
                .targetBranch(targetBranch)
                .state(mapAzureStatus(pr.getStatus(), pr.isDraft()))
                .isDraft(pr.isDraft())
                .createdAt(pr.getCreationDate())
                .closedAt(pr.getClosedDate())
                .mergedAt("completed".equalsIgnoreCase(pr.getStatus()) ? pr.getClosedDate() : null)
                .mergeCommitSha(pr.getLastMergeCommitId())
                .webUrl(pr.getWebUrl())
                .commitShas(pr.getCommitShas() != null ? new ArrayList<>(pr.getCommitShas()) : null)
                .hasConflicts("conflicts".equalsIgnoreCase(pr.getMergeStatus()))
                .build();
    }

    private PullRequestState mapAzureStatus(String status, boolean isDraft) {
        if (isDraft) return PullRequestState.DRAFT;
        return switch (status != null ? status.toLowerCase() : "") {
            case "active" -> PullRequestState.OPEN;
            case "completed" -> PullRequestState.MERGED;
            case "abandoned" -> PullRequestState.CLOSED;
            default -> PullRequestState.OPEN;
        };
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
        // Azure DevOps doesn't have a global search API - filter client-side
        List<RepositoryResponse> allRepos = listAccessibleRepositories(token);
        if (query == null || query.isBlank()) {
            return allRepos;
        }
        String lowerQuery = query.toLowerCase();
        return allRepos.stream()
                .filter(repo -> repo.name().toLowerCase().contains(lowerQuery) ||
                        (repo.fullName() != null && repo.fullName().toLowerCase().contains(lowerQuery)))
                .collect(Collectors.toList());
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
