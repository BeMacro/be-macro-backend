package com.bemacro.integration.gitlab.application.service;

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
import com.bemacro.integration.gitlab.application.handler.ConnectionHandler;
import com.bemacro.integration.gitlab.application.handler.GroupHandler;
import com.bemacro.integration.gitlab.application.handler.MergeRequestHandler;
import com.bemacro.integration.gitlab.application.handler.ProjectHandler;
import com.bemacro.integration.gitlab.domain.GitLabEndpoint;
import com.bemacro.integration.gitlab.domain.MRState;
import com.bemacro.integration.gitlab.domain.MergeRequestDTO;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * GitLab integration service.
 * Extends AbstractScmIntegrationService for common SCM patterns.
 * Registered as "gitlab".
 */
@Service("gitlab")
@Slf4j
public class GitLabService extends AbstractScmIntegrationService {

    private static final String PLATFORM_NAME = "GitLab";

    private final ConnectionHandler connectionHandler;
    private final GroupHandler groupHandler;
    private final ProjectHandler projectHandler;
    private final MergeRequestHandler mergeRequestHandler;

    public GitLabService(
            ConnectionHandler connectionHandler,
            GroupHandler groupHandler,
            ProjectHandler projectHandler,
            MergeRequestHandler mergeRequestHandler,
            IntegrationHttpClient httpClient,
            JsonResponseParser jsonParser) {
        super(httpClient, jsonParser);
        this.connectionHandler = connectionHandler;
        this.groupHandler = groupHandler;
        this.projectHandler = projectHandler;
        this.mergeRequestHandler = mergeRequestHandler;
    }

    // ==================== ABSTRACT METHOD IMPLEMENTATIONS ====================

    @Override
    protected String getPlatformName() {
        return PLATFORM_NAME;
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("PRIVATE-TOKEN", token);
        return headers;
    }

    @Override
    protected String getUserEndpoint() {
        return GitLabEndpoint.USER.toUrl(null);
    }

    @Override
    protected TokenValidationResponse parseTokenValidationResponse(JsonNode root) {
        return TokenValidationResponse.success(
                root.get("username").asText(),
                root.get("name").asText(),
                jsonParser.getString(root, "email"),
                jsonParser.getString(root, "avatar_url"));
    }

    @Override
    protected List<OrganizationResponse> doListOrganizations(String token, TokenValidationResponse validation) {
        return groupHandler.listGroups(token, validation.username(), validation.username());
    }

    // ==================== INTERFACE IMPLEMENTATIONS ====================

    @Override
    @CircuitBreaker(name = "gitlab", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing GitLab connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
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

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        String projectPath = URLEncoder.encode(owner + "/" + repo, StandardCharsets.UTF_8);
        List<MergeRequestDTO> mergeRequests = mergeRequestHandler.fetchMergeRequests(projectPath, token, null, null);

        if (state != null && !state.equalsIgnoreCase("all")) {
            MRState targetState = parseState(state);
            mergeRequests = mergeRequests.stream()
                    .filter(mr -> mr.getState() == targetState)
                    .collect(Collectors.toList());
        }

        return mergeRequests.stream()
                .map(this::mapToPullRequestResponse)
                .collect(Collectors.toList());
    }

    // ==================== PLATFORM-SPECIFIC HELPERS ====================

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

    // ==================== ALIASES FOR GITLAB TERMINOLOGY ====================

    public List<RepositoryResponse> listProjects(String token, String groupId, boolean isPersonal) {
        return listRepositories(token, groupId, isPersonal);
    }

    public List<OrganizationResponse> listGroups(String token) {
        return listOrganizations(token);
    }

    public List<RepositoryResponse> listAccessibleProjects(String token) {
        return listAccessibleRepositories(token);
    }

    public List<RepositoryResponse> searchAccessibleProjects(String token, String query) {
        return searchAccessibleRepositories(token, query);
    }

    // ==================== FALLBACK ====================

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        return handleTestConnectionFallback(request, t);
    }
}
