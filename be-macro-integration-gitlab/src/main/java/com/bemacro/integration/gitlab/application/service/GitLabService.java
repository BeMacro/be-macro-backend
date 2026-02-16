package com.bemacro.integration.gitlab.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.adapter.IntegrationSourceCodeManagementAdapter;
import com.bemacro.integration.core.model.OrganizationResponse;
import com.bemacro.integration.core.model.PullRequestResponse;
import com.bemacro.integration.core.model.RepositoryResponse;
import com.bemacro.integration.core.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.core.model.TokenValidationResponse;
import com.bemacro.integration.core.model.PullRequestState;
import com.bemacro.integration.gitlab.application.handler.ConnectionHandler;
import com.bemacro.integration.gitlab.application.handler.GroupHandler;
import com.bemacro.integration.gitlab.application.handler.MergeRequestHandler;
import com.bemacro.integration.gitlab.application.handler.ProjectHandler;
import com.bemacro.integration.gitlab.domain.MRState;
import com.bemacro.integration.gitlab.domain.MergeRequestDTO;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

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
    private final MergeRequestHandler mergeRequestHandler;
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
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        // GitLab uses URL-encoded project path (owner/repo)
        String projectPath = URLEncoder.encode(owner + "/" + repo, StandardCharsets.UTF_8);

        // Fetch merge requests
        List<MergeRequestDTO> mergeRequests = mergeRequestHandler.fetchMergeRequests(
                projectPath, token, null, null);

        // Filter by state if specified
        if (state != null && !state.equalsIgnoreCase("all")) {
            MRState targetState = parseState(state);
            mergeRequests = mergeRequests.stream()
                    .filter(mr -> mr.getState() == targetState)
                    .collect(Collectors.toList());
        }

        // Map to PullRequestResponse
        return mergeRequests.stream()
                .map(this::mapToPullRequestResponse)
                .collect(Collectors.toList());
    }

    private MRState parseState(String state) {
        return switch (state.toLowerCase()) {
            case "open", "opened" -> MRState.OPENED;
            case "merged" -> MRState.MERGED;
            case "closed" -> MRState.CLOSED;
            default -> MRState.OPENED;
        };
    }

    private PullRequestResponse mapToPullRequestResponse(MergeRequestDTO mr) {
        return PullRequestResponse.builder()
                .externalId(String.valueOf(mr.getId()))
                .number(mr.getIid())
                .title(mr.getTitle())
                .description(mr.getDescription())
                .authorUsername(mr.getAuthorUsername())
                .authorEmail(mr.getAuthorEmail())
                .sourceBranch(mr.getSourceBranch())
                .targetBranch(mr.getTargetBranch())
                .state(mapState(mr.getState(), mr.isDraft() || mr.isWorkInProgress()))
                .isDraft(mr.isDraft() || mr.isWorkInProgress())
                .createdAt(mr.getCreatedAt())
                .updatedAt(mr.getUpdatedAt())
                .mergedAt(mr.getMergedAt())
                .closedAt(mr.getClosedAt())
                .mergedBy(mr.getMergedBy())
                .mergeCommitSha(mr.getMergeCommitSha())
                .webUrl(mr.getWebUrl())
                .additions(mr.getAdditions())
                .deletions(mr.getDeletions())
                .filesChanged(mr.getChangesCount())
                .commitShas(mr.getCommitShas() != null ? new ArrayList<>(mr.getCommitShas()) : null)
                .build();
    }

    private PullRequestState mapState(MRState mrState, boolean isDraft) {
        if (isDraft) return PullRequestState.DRAFT;
        return switch (mrState) {
            case OPENED -> PullRequestState.OPEN;
            case MERGED -> PullRequestState.MERGED;
            case CLOSED, LOCKED -> PullRequestState.CLOSED;
        };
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

    @Override
    public List<RepositoryResponse> searchRepositories(String token, String orgId, String query, boolean isPersonal) {
        return projectHandler.listProjects(token, orgId, isPersonal);
    }

    @Override
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        return projectHandler.searchAccessibleProjects(token, query);
    }

    @Override
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        return projectHandler.verifyRepository(token, repositoryUrl);
    }

    /** Alias for searchAccessibleRepositories. */
    public List<RepositoryResponse> searchAccessibleProjects(String token, String query) {
        return searchAccessibleRepositories(token, query);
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
