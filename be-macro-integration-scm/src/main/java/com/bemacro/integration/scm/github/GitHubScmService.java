package com.bemacro.integration.scm.github;

import com.bemacro.integration.core.application.service.AbstractScmIntegrationService;
import com.bemacro.integration.core.infrastructure.engine.FetchContext;
import com.bemacro.integration.core.infrastructure.engine.IntegrationEngine;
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
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service("github")
@Slf4j
public class GitHubScmService extends AbstractScmIntegrationService {

    private static final String PLATFORM_NAME = "GitHub";
    private static final int DEFAULT_PAGE_SIZE = 100;
    private static final Pattern GITHUB_URL_PATTERN = Pattern.compile("github\\.com[/:]([^/]+)/([^/]+?)(?:\\.git)?/?$");

    private final IntegrationEngine engine;

    public GitHubScmService(IntegrationHttpClient httpClient,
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
        return GitHubPolicies.githubHeaders(token);
    }

    @Override
    protected String getUserEndpoint() {
        return GitHubEndpoint.USER.toUrl(null);
    }

    @Override
    protected TokenValidationResponse parseTokenValidationResponse(JsonNode root) {
        return TokenValidationResponse.success(
                jsonParser.getString(root, "login"),
                jsonParser.getString(root, "name"),
                jsonParser.getString(root, "email"),
                jsonParser.getString(root, "avatar_url"));
    }

    @Override
    protected List<OrganizationResponse> doListOrganizations(String token, TokenValidationResponse validation) {
        List<OrganizationResponse> organizations = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        // Personal account first
        organizations.add(OrganizationResponse.builder()
                .id(validation.username())
                .name(validation.username() + " (personal)")
                .repositoryCount(0)
                .build());

        String url = GitHubEndpoint.USER_ORGS.toUrl(null) + "?per_page=100";
        try {
            String response = httpClient.get(url, headers);
            JsonNode orgsArray = jsonParser.parse(response);
            for (JsonNode orgNode : orgsArray) {
                organizations.add(GitHubMappers.toOrganization(orgNode, jsonParser));
            }
        } catch (Exception e) {
            log.error("Failed to fetch GitHub organizations", e);
        }

        return organizations;
    }

    // ==================== Interface Implementations ====================

    @Override
    @CircuitBreaker(name = "github", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String token = request.getCredentials().get("token");
        String baseUrl = request.getUrl();
        try {
            String url = GitHubEndpoint.USER.toUrl(baseUrl);
            String response = httpClient.get(url, token);
            JsonNode userNode = jsonParser.parse(response);
            String login = jsonParser.getString(userNode, "login");
            String name = jsonParser.getString(userNode, "name", login);

            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(login)
                    .message("Successfully connected to GitHub as " + name)
                    .build();
        } catch (Exception e) {
            log.error("GitHub connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        FetchContext ctx = FetchContext.of(token, owner + "/" + repo);
        return engine.fetch(GitHubPolicies.pullRequests(owner, repo, state), ctx);
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal) {
        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        String baseUrl;
        if (isPersonal) {
            baseUrl = GitHubEndpoint.USER_REPOS.toUrl(null).replace("{username}", organization);
        } else {
            baseUrl = GitHubEndpoint.ORG_REPOS.toUrl(null).replace("{org}", organization);
        }

        String url = baseUrl + "?per_page=" + DEFAULT_PAGE_SIZE + "&sort=updated&page=1";
        try {
            String response = httpClient.get(url, headers);
            JsonNode reposArray = jsonParser.parse(response);
            if (reposArray.isArray()) {
                for (JsonNode repoNode : reposArray) {
                    repositories.add(GitHubMappers.toRepository(repoNode, jsonParser));
                }
            }
        } catch (Exception e) {
            log.error("Failed to fetch repositories for {}", organization, e);
        }

        return repositories;
    }

    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        FetchContext ctx = FetchContext.of(token, null);
        return engine.fetch(GitHubPolicies.accessibleRepositories(), ctx);
    }

    @Override
    public List<RepositoryResponse> searchRepositories(String token, String orgOrUsername, String query,
                                                        boolean isPersonal) {
        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        String qualifier = isPersonal ? "user:" : "org:";
        String searchQuery = qualifier + orgOrUsername;
        if (query != null && !query.isBlank()) {
            searchQuery += " " + query;
        }
        searchQuery += " fork:true";

        String encodedQuery = URLEncoder.encode(searchQuery, StandardCharsets.UTF_8);
        String url = GitHubEndpoint.SEARCH_REPOS.toUrl(null)
                + "?q=" + encodedQuery
                + "&sort=updated&order=desc&per_page=" + DEFAULT_PAGE_SIZE;

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode items = root.get("items");
            if (items != null && items.isArray()) {
                for (JsonNode repoNode : items) {
                    repositories.add(GitHubMappers.toRepository(repoNode, jsonParser));
                }
            }
        } catch (Exception e) {
            log.error("Failed to search repositories for {} with query {}", orgOrUsername, query, e);
        }

        return repositories;
    }

    @Override
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        if (query == null || query.isBlank()) {
            return listAccessibleRepositories(token);
        }

        List<RepositoryResponse> repositories = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        String searchQuery = query + " fork:true";
        String encodedQuery = URLEncoder.encode(searchQuery, StandardCharsets.UTF_8);
        String url = GitHubEndpoint.SEARCH_REPOS.toUrl(null)
                + "?q=" + encodedQuery
                + "&sort=updated&order=desc&per_page=" + DEFAULT_PAGE_SIZE;

        try {
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode items = root.get("items");
            if (items != null && items.isArray()) {
                for (JsonNode repoNode : items) {
                    repositories.add(GitHubMappers.toRepository(repoNode, jsonParser));
                }
            }
            repositories.sort(Comparator.comparing(RepositoryResponse::name, String.CASE_INSENSITIVE_ORDER));
        } catch (Exception e) {
            log.error("Failed to search accessible repositories with query {}", query, e);
        }

        return repositories;
    }

    @Override
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        Matcher matcher = GITHUB_URL_PATTERN.matcher(repositoryUrl);
        if (!matcher.find()) {
            return RepositoryVerificationResponse.failure("Invalid GitHub repository URL format");
        }

        String owner = matcher.group(1);
        String repo = matcher.group(2);
        HttpHeaders headers = createAuthHeaders(token);
        String url = GitHubEndpoint.REPO.toUrl(null)
                .replace("{owner}", owner)
                .replace("{repo}", repo);

        try {
            String response = httpClient.get(url, headers);
            JsonNode repoNode = jsonParser.parse(response);
            String fullName = repoNode.get("full_name").asText();
            String repoName = repoNode.get("name").asText();
            String defaultBranch = jsonParser.getString(repoNode, "default_branch");
            boolean isPrivate = repoNode.get("private").asBoolean();
            String organization = fullName.contains("/") ? fullName.split("/")[0] : owner;

            return RepositoryVerificationResponse.success(
                    "GITHUB", organization, repoName, fullName,
                    defaultBranch != null ? defaultBranch : "main", isPrivate);
        } catch (Exception e) {
            log.error("Failed to verify repository: {} - {}", repositoryUrl, e.getMessage());
            return RepositoryVerificationResponse.failure(
                    "Repository not found or token lacks access: " + e.getMessage());
        }
    }

    // ==================== Fallback ====================

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        return handleTestConnectionFallback(request, t);
    }
}
