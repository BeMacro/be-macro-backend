package com.bemacro.integration.azure.scm.application.service;

import com.bemacro.integration.azure.scm.application.handler.ConnectionHandler;
import com.bemacro.integration.azure.scm.application.handler.OrganizationHandler;
import com.bemacro.integration.azure.scm.application.handler.PullRequestHandler;
import com.bemacro.integration.azure.scm.application.handler.RepositoryListHandler;
import com.bemacro.integration.azure.scm.domain.AzureDevOpsEndpoint;
import com.bemacro.integration.azure.scm.domain.AzureDevOpsPRDTO;
import com.bemacro.integration.core.application.service.AbstractScmIntegrationService;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.PullRequestState;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.presentation.model.TokenValidationResponse;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Azure DevOps SCM integration service.
 * Extends AbstractScmIntegrationService for common SCM patterns.
 * Registered as "azure" for IntegrationScmPort map.
 */
@Service("azure")
@Slf4j
public class AzureDevOpsScmService extends AbstractScmIntegrationService {

    private static final String PLATFORM_NAME = "Azure DevOps";

    private final ConnectionHandler connectionHandler;
    private final OrganizationHandler organizationHandler;
    private final RepositoryListHandler repositoryHandler;
    private final PullRequestHandler pullRequestHandler;

    public AzureDevOpsScmService(
            ConnectionHandler connectionHandler,
            OrganizationHandler organizationHandler,
            RepositoryListHandler repositoryHandler,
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
        String encodedToken = Base64.getEncoder().encodeToString((":" + token).getBytes());
        headers.set("Authorization", "Basic " + encodedToken);
        return headers;
    }

    @Override
    protected String getUserEndpoint() {
        return AzureDevOpsEndpoint.PROFILE.toUrl(null);
    }

    @Override
    protected TokenValidationResponse parseTokenValidationResponse(JsonNode root) {
        return TokenValidationResponse.success(
                jsonParser.getString(root, "id"),
                jsonParser.getString(root, "displayName"),
                jsonParser.getString(root, "emailAddress"),
                null);
    }

    @Override
    protected List<OrganizationResponse> doListOrganizations(String token, TokenValidationResponse validation) {
        return organizationHandler.listOrganizations(token, validation.username());
    }

    // ==================== INTERFACE IMPLEMENTATIONS ====================

    @Override
    @CircuitBreaker(name = "azure", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Azure DevOps connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal) {
        List<RepositoryResponse> allRepos = new ArrayList<>();
        var projects = repositoryHandler.listProjects(token, organization);
        for (var project : projects) {
            try {
                allRepos.addAll(repositoryHandler.listRepositories(token, organization, project.name()));
            } catch (Exception e) {
                log.warn("Failed to fetch repositories for project {} in organization {}",
                        project.name(), organization, e);
            }
        }
        return allRepos;
    }

    @Override
    public List<RepositoryResponse> searchRepositories(String token, String orgId, String query, boolean isPersonal) {
        return listRepositories(token, orgId, isPersonal);
    }

    @Override
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        return repositoryHandler.verifyRepository(token, repositoryUrl);
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        String organization = owner;
        String project;
        String repositoryId;

        if (repo.contains("/")) {
            String[] parts = repo.split("/", 2);
            project = parts[0];
            repositoryId = parts[1];
        } else {
            project = repo;
            repositoryId = repo;
        }

        List<AzureDevOpsPRDTO> pullRequests = pullRequestHandler.fetchPullRequests(
                organization, project, repositoryId, token, null);

        if (state != null && !state.equalsIgnoreCase("all")) {
            String targetStatus = mapStateToAzureStatus(state);
            pullRequests = pullRequests.stream()
                    .filter(pr -> targetStatus.equalsIgnoreCase(pr.getStatus()))
                    .collect(Collectors.toList());
        }

        return pullRequests.stream()
                .map(this::mapToPullRequestResponse)
                .collect(Collectors.toList());
    }

    // ==================== PLATFORM-SPECIFIC HELPERS ====================

    private String mapStateToAzureStatus(String state) {
        return switch (state.toLowerCase()) {
            case "open" -> "active";
            case "merged" -> "completed";
            case "closed" -> "abandoned";
            default -> "all";
        };
    }

    private PullRequestResponse mapToPullRequestResponse(AzureDevOpsPRDTO pr) {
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

    // ==================== FALLBACK ====================

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        return handleTestConnectionFallback(request, t);
    }
}
