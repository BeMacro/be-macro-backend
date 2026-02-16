package com.bemacro.integration.bitbucket.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.adapter.IntegrationSourceCodeManagementAdapter;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.bitbucket.application.handler.ConnectionHandler;
import com.bemacro.integration.bitbucket.application.handler.PullRequestHandler;
import com.bemacro.integration.bitbucket.domain.BitbucketPRDTO;
import com.bemacro.integration.core.model.PullRequestState;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
    private final PullRequestHandler pullRequestHandler;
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
        List<RepositoryResponse> allRepos = new ArrayList<>();
        try {
            // Get all workspaces
            List<OrganizationResponse> workspaces = listOrganizations(token);

            // For each workspace, get all repositories
            for (OrganizationResponse workspace : workspaces) {
                try {
                    allRepos.addAll(listRepositories(token, workspace.id(), false));
                } catch (Exception e) {
                    log.warn("Failed to fetch repositories for workspace {}", workspace.id(), e);
                }
            }
        } catch (Exception e) {
            log.error("Failed to list accessible repositories", e);
        }
        return allRepos;
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        // Bitbucket: owner=workspace, repo=repoSlug
        Map<String, String> credentials = Map.of("token", token);

        // Fetch pull requests
        List<BitbucketPRDTO> pullRequests = pullRequestHandler.fetchPullRequests(
                owner, repo, credentials, null);

        // Filter by state if specified
        if (state != null && !state.equalsIgnoreCase("all")) {
            String targetState = mapStateToBitbucketState(state);
            pullRequests = pullRequests.stream()
                    .filter(pr -> targetState.equalsIgnoreCase(pr.getState()))
                    .collect(Collectors.toList());
        }

        // Map to PullRequestResponse
        return pullRequests.stream()
                .map(this::mapToPullRequestResponse)
                .collect(Collectors.toList());
    }

    private String mapStateToBitbucketState(String state) {
        return switch (state.toLowerCase()) {
            case "open" -> "OPEN";
            case "merged" -> "MERGED";
            case "closed" -> "DECLINED";
            default -> state.toUpperCase();
        };
    }

    private PullRequestResponse mapToPullRequestResponse(BitbucketPRDTO pr) {
        return PullRequestResponse.builder()
                .externalId(String.valueOf(pr.getId()))
                .number(pr.getId().intValue())
                .title(pr.getTitle())
                .description(pr.getDescription())
                .authorName(pr.getAuthorDisplayName())
                .authorUsername(pr.getAuthorUsername())
                .sourceBranch(pr.getSourceBranch())
                .targetBranch(pr.getTargetBranch())
                .state(mapBitbucketState(pr.getState()))
                .isDraft(false) // Bitbucket doesn't have draft state
                .createdAt(pr.getCreatedOn())
                .updatedAt(pr.getUpdatedOn())
                .mergedAt("MERGED".equalsIgnoreCase(pr.getState()) ? pr.getUpdatedOn() : null)
                .webUrl(pr.getWebUrl())
                .commentsCount(pr.getCommentCount())
                .commitShas(pr.getCommitShas() != null ? new ArrayList<>(pr.getCommitShas()) : null)
                .build();
    }

    private PullRequestState mapBitbucketState(String state) {
        return switch (state != null ? state.toUpperCase() : "") {
            case "OPEN" -> PullRequestState.OPEN;
            case "MERGED" -> PullRequestState.MERGED;
            case "DECLINED", "SUPERSEDED" -> PullRequestState.CLOSED;
            default -> PullRequestState.OPEN;
        };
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
        // Bitbucket doesn't have a global search API - filter client-side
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
