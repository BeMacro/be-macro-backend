package com.bemacro.integration.bitbucket.application.service;

import com.bemacro.integration.bitbucket.application.handler.ConnectionHandler;
import com.bemacro.integration.bitbucket.application.handler.PullRequestHandler;
import com.bemacro.integration.bitbucket.application.handler.RepositoryListHandler;
import com.bemacro.integration.bitbucket.application.handler.WorkspaceHandler;
import com.bemacro.integration.bitbucket.domain.BitbucketEndpoint;
import com.bemacro.integration.bitbucket.domain.BitbucketPRDTO;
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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Bitbucket integration service.
 * Extends AbstractScmIntegrationService for common SCM patterns.
 * Registered as "bitbucket".
 */
@Service("bitbucket")
@Slf4j
public class BitbucketService extends AbstractScmIntegrationService {

    private static final String PLATFORM_NAME = "Bitbucket";

    private final ConnectionHandler connectionHandler;
    private final WorkspaceHandler workspaceHandler;
    private final RepositoryListHandler repositoryHandler;
    private final PullRequestHandler pullRequestHandler;

    public BitbucketService(
            ConnectionHandler connectionHandler,
            WorkspaceHandler workspaceHandler,
            RepositoryListHandler repositoryHandler,
            PullRequestHandler pullRequestHandler,
            IntegrationHttpClient httpClient,
            JsonResponseParser jsonParser) {
        super(httpClient, jsonParser);
        this.connectionHandler = connectionHandler;
        this.workspaceHandler = workspaceHandler;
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
        return BitbucketEndpoint.USER.toUrl(null);
    }

    @Override
    protected TokenValidationResponse parseTokenValidationResponse(JsonNode root) {
        return TokenValidationResponse.success(
                jsonParser.getString(root, "username"),
                jsonParser.getString(root, "display_name"),
                null, // Email usually separate endpoint
                jsonParser.getString(root.path("links").path("avatar"), "href"));
    }

    @Override
    protected List<OrganizationResponse> doListOrganizations(String token, TokenValidationResponse validation) {
        return workspaceHandler.listWorkspaces(token);
    }

    // ==================== INTERFACE IMPLEMENTATIONS ====================

    @Override
    @CircuitBreaker(name = "bitbucket", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Bitbucket connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal) {
        return repositoryHandler.listRepositories(token, organization);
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
        Map<String, String> credentials = Map.of("token", token);
        List<BitbucketPRDTO> pullRequests = pullRequestHandler.fetchPullRequests(owner, repo, credentials, null);

        if (state != null && !state.equalsIgnoreCase("all")) {
            String targetState = mapStateToBitbucketState(state);
            pullRequests = pullRequests.stream()
                    .filter(pr -> targetState.equalsIgnoreCase(pr.getState()))
                    .collect(Collectors.toList());
        }

        return pullRequests.stream()
                .map(this::mapToPullRequestResponse)
                .collect(Collectors.toList());
    }

    // ==================== PLATFORM-SPECIFIC HELPERS ====================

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

    // ==================== ALIASES FOR BITBUCKET TERMINOLOGY ====================

    public List<OrganizationResponse> listWorkspaces(String token) {
        return listOrganizations(token);
    }

    // ==================== FALLBACK ====================

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        return handleTestConnectionFallback(request, t);
    }
}
