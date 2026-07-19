package com.bemacro.git.infrastructure.adapter.scm.github;

import com.bemacro.git.application.service.AbstractScmIntegrationService;
import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.PullRequestResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryVerificationResponse;
import com.bemacro.git.presentation.dto.scm.TokenValidationResponse;
import com.bemacro.http.client.EnrichmentExecutor;
import com.bemacro.http.engine.FetchContext;
import com.bemacro.http.engine.IntegrationEngine;
import com.bemacro.http.client.IntegrationHttpClient;
import com.bemacro.http.parser.JsonResponseParser;
import com.bemacro.http.model.TestConnectionRequest;
import com.bemacro.http.model.TestConnectionResponse;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import com.bemacro.exception.BusinessException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service("github")
@Slf4j
public class GitHubScmService extends AbstractScmIntegrationService {

    private static final String PLATFORM_NAME = "GitHub";
    private static final int DEFAULT_PAGE_SIZE = 100;
    private static final Pattern GITHUB_URL_PATTERN = Pattern.compile("github\\.com[/:]([^/]+)/([^/]+?)(?:\\.git)?/?$");

    private final IntegrationEngine engine;
    private final EnrichmentExecutor enrichmentExecutor;

    public GitHubScmService(IntegrationHttpClient httpClient,
                            JsonResponseParser jsonParser,
                            IntegrationEngine engine,
                            EnrichmentExecutor enrichmentExecutor) {
        super(httpClient, jsonParser);
        this.engine = engine;
        this.enrichmentExecutor = enrichmentExecutor;
    }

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
        HttpHeaders headers = createAuthHeaders(token);
        String url = GitHubEndpoint.USER_ORGS.toUrl(null) + "?per_page=100";

        List<OrganizationResponse> fetchedOrgs = enrichmentExecutor.fetchSoftly("fetch GitHub organizations", () -> {
            List<OrganizationResponse> organizations = new ArrayList<>();
            String response = httpClient.get(url, headers);
            JsonNode orgsArray = jsonParser.parse(response);
            for (JsonNode orgNode : orgsArray) {
                organizations.add(GitHubMappers.toOrganization(orgNode, jsonParser));
            }
            return organizations;
        }, List.of());

        List<OrganizationResponse> organizations = new ArrayList<>();
        organizations.add(OrganizationResponse.builder()
                .id(validation.username())
                .name(validation.username() + " (personal)")
                .repositoryCount(0)
                .build());
        organizations.addAll(fetchedOrgs);
        return organizations;
    }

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
        } catch (BusinessException e) {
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
        FetchContext ctx = FetchContext.of(token, organization);
        if (isPersonal) {
            return engine.fetch(GitHubPolicies.userRepositories(organization), ctx);
        }
        return engine.fetch(GitHubPolicies.organizationRepositories(organization), ctx);
    }

    @Override
    public List<RepositoryResponse> listAccessibleRepositories(String token) {
        FetchContext ctx = FetchContext.of(token, null);
        return engine.fetch(GitHubPolicies.accessibleRepositories(), ctx);
    }

    @Override
    public List<RepositoryResponse> searchRepositories(String token, String orgOrUsername, String query,
                                                        boolean isPersonal) {
        HttpHeaders headers = createAuthHeaders(token);

        String qualifier = isPersonal ? "user:" : "org:";
        String searchQuery = qualifier + orgOrUsername;
        if (StringUtils.isNotBlank(query)) {
            searchQuery += " " + query;
        }
        searchQuery += " fork:true";

        String encodedQuery = URLEncoder.encode(searchQuery, StandardCharsets.UTF_8);
        String url = GitHubEndpoint.SEARCH_REPOS.toUrl(null)
                + "?q=" + encodedQuery
                + "&sort=updated&order=desc&per_page=" + DEFAULT_PAGE_SIZE;

        return enrichmentExecutor.fetchSoftly(
                "search repositories for " + orgOrUsername + " with query " + query, () -> {
            List<RepositoryResponse> repositories = new ArrayList<>();
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode items = root.get("items");
            if (items != null && items.isArray()) {
                for (JsonNode repoNode : items) {
                    repositories.add(GitHubMappers.toRepository(repoNode, jsonParser));
                }
            }
            return repositories;
        }, List.of());
    }

    @Override
    public List<RepositoryResponse> searchAccessibleRepositories(String token, String query) {
        if (StringUtils.isBlank(query)) {
            return listAccessibleRepositories(token);
        }

        HttpHeaders headers = createAuthHeaders(token);

        String searchQuery = query + " fork:true";
        String encodedQuery = URLEncoder.encode(searchQuery, StandardCharsets.UTF_8);
        String url = GitHubEndpoint.SEARCH_REPOS.toUrl(null)
                + "?q=" + encodedQuery
                + "&sort=updated&order=desc&per_page=" + DEFAULT_PAGE_SIZE;

        return enrichmentExecutor.fetchSoftly("search accessible repositories with query " + query, () -> {
            List<RepositoryResponse> repositories = new ArrayList<>();
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode items = root.get("items");
            if (items != null && items.isArray()) {
                for (JsonNode repoNode : items) {
                    repositories.add(GitHubMappers.toRepository(repoNode, jsonParser));
                }
            }
            repositories.sort(Comparator.comparing(RepositoryResponse::name, String.CASE_INSENSITIVE_ORDER));
            return repositories;
        }, List.of());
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
                    Objects.nonNull(defaultBranch) ? defaultBranch : "main", isPrivate);
        } catch (BusinessException e) {
            log.error("Failed to verify repository: {} - {}", repositoryUrl, e.getMessage());
            return RepositoryVerificationResponse.failure(
                    "Repository not found or token lacks access: " + e.getMessage());
        }
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        return handleTestConnectionFallback(request, t);
    }
}