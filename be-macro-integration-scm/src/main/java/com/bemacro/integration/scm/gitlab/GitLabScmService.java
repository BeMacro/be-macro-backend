package com.bemacro.integration.scm.gitlab;

import com.bemacro.integration.core.application.service.AbstractScmIntegrationService;
import com.bemacro.integration.core.infrastructure.engine.FetchContext;
import com.bemacro.integration.core.infrastructure.engine.IntegrationEngine;
import com.bemacro.integration.core.infrastructure.http.HeaderFactories;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.bemacro.integration.core.presentation.model.OrganizationResponse;
import com.bemacro.integration.core.presentation.model.PullRequestResponse;
import com.bemacro.integration.core.presentation.model.RepositoryResponse;
import com.bemacro.integration.core.presentation.model.RepositoryVerificationResponse;
import com.bemacro.integration.core.presentation.model.TestConnectionRequest;
import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import com.bemacro.integration.core.presentation.model.TokenValidationResponse;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service("gitlab")
@Slf4j
public class GitLabScmService extends AbstractScmIntegrationService {

    private static final String PLATFORM_NAME = "GitLab";
    private static final Pattern GITLAB_URL_PATTERN = Pattern.compile("gitlab\\.com[/:](.+?)(?:\\.git)?/?$");

    private final IntegrationEngine engine;

    public GitLabScmService(IntegrationHttpClient httpClient,
                            JsonResponseParser jsonParser,
                            IntegrationEngine engine) {
        super(httpClient, jsonParser);
        this.engine = engine;
    }

    // ==================== Abstract Method Implementations ====================

    @Override
    protected String getPlatformName() {
        return PLATFORM_NAME;
    }

    @Override
    protected HttpHeaders createAuthHeaders(String token) {
        return HeaderFactories.privateToken(token);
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
        List<OrganizationResponse> groups = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        // Personal namespace first
        groups.add(OrganizationResponse.builder()
                .id(validation.username())
                .name(validation.username() + " (personal)")
                .repositoryCount(0)
                .build());

        String url = GitLabEndpoint.GROUPS.toUrl(null) + "?per_page=100&min_access_level=10";
        try {
            String response = httpClient.get(url, headers);
            JsonNode groupsArray = jsonParser.parse(response);
            for (JsonNode groupNode : groupsArray) {
                groups.add(GitLabMappers.toOrganization(groupNode, jsonParser));
            }
        } catch (Exception e) {
            log.error("Failed to fetch GitLab groups", e);
        }

        return groups;
    }

    // ==================== Interface Implementations ====================

    @Override
    @CircuitBreaker(name = "gitlab", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String token = request.getCredentials().get("token");
        String baseUrl = request.getUrl();
        try {
            String url = GitLabEndpoint.USER.toUrl(baseUrl);
            HttpHeaders headers = httpClient.createTokenHeaders("PRIVATE-TOKEN", token);
            String response = httpClient.get(url, headers);
            JsonNode userNode = jsonParser.parse(response);
            String username = jsonParser.getString(userNode, "username");
            String name = jsonParser.getString(userNode, "name", username);

            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(username)
                    .message("Successfully connected to GitLab as " + name)
                    .build();
        } catch (Exception e) {
            log.error("GitLab connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        String projectPath = URLEncoder.encode(owner + "/" + repo, StandardCharsets.UTF_8);
        FetchContext ctx = FetchContext.of(token, projectPath);
        return engine.fetch(GitLabPolicies.mergeRequests(projectPath, "all"), ctx);
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal) {
        FetchContext ctx = FetchContext.of(token, organization);
        if (isPersonal) {
            return engine.fetch(GitLabPolicies.userRepositories(organization), ctx);
        }
        return engine.fetch(GitLabPolicies.groupRepositories(organization), ctx);
    }

    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        List<RepositoryResponse> projects = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        String url = GitLabEndpoint.ACCESSIBLE_PROJECTS.toUrl(null)
                + "?membership=true&per_page=100&order_by=name&sort=asc";
        try {
            String response = httpClient.get(url, headers);
            JsonNode projectsArray = jsonParser.parse(response);
            if (projectsArray.isArray()) {
                for (JsonNode projectNode : projectsArray) {
                    projects.add(GitLabMappers.toRepository(projectNode, jsonParser));
                }
            }
        } catch (Exception e) {
            log.error("Failed to fetch accessible GitLab projects", e);
        }

        return projects;
    }

    @Override
    public List<RepositoryResponse> searchRepositories(String token, String orgId, String query, boolean isPersonal) {
        return listRepositories(token, orgId, isPersonal);
    }

    @Override
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        if (query == null || query.isBlank()) {
            return listAccessibleRepositories(token);
        }

        List<RepositoryResponse> projects = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        String url = GitLabEndpoint.ACCESSIBLE_PROJECTS.toUrl(null)
                + "?membership=true&search=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
                + "&per_page=100&order_by=name&sort=asc";
        try {
            String response = httpClient.get(url, headers);
            JsonNode projectsArray = jsonParser.parse(response);
            if (projectsArray.isArray()) {
                for (JsonNode projectNode : projectsArray) {
                    projects.add(GitLabMappers.toRepository(projectNode, jsonParser));
                }
            }
        } catch (Exception e) {
            log.error("Failed to search accessible GitLab projects with query {}", query, e);
        }

        return projects;
    }

    @Override
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        Matcher matcher = GITLAB_URL_PATTERN.matcher(repositoryUrl);
        if (!matcher.find()) {
            return RepositoryVerificationResponse.failure("Invalid GitLab repository URL format");
        }

        String projectPath = matcher.group(1);
        String encodedPath = URLEncoder.encode(projectPath, StandardCharsets.UTF_8);
        HttpHeaders headers = createAuthHeaders(token);
        String url = GitLabEndpoint.PROJECT.toUrl(null).replace("{projectId}", encodedPath);

        try {
            String response = httpClient.get(url, headers);
            JsonNode projectNode = jsonParser.parse(response);
            String fullName = projectNode.get("path_with_namespace").asText();
            String projectName = projectNode.get("name").asText();
            String defaultBranch = jsonParser.getString(projectNode, "default_branch");
            boolean isPrivate = "private".equals(jsonParser.getString(projectNode, "visibility"));
            String namespace = fullName.contains("/")
                    ? fullName.substring(0, fullName.lastIndexOf('/'))
                    : fullName;

            return RepositoryVerificationResponse.success(
                    "GITLAB", namespace, projectName, fullName,
                    defaultBranch != null ? defaultBranch : "main", isPrivate);
        } catch (Exception e) {
            log.error("Failed to verify GitLab project: {} - {}", repositoryUrl, e.getMessage());
            return RepositoryVerificationResponse.failure(
                    "Project not found or token lacks access: " + e.getMessage());
        }
    }

    // ==================== Fallback ====================

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        return handleTestConnectionFallback(request, t);
    }
}
