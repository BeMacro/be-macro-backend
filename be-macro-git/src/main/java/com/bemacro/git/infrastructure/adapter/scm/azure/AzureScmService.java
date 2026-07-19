package com.bemacro.git.infrastructure.adapter.scm.azure;

import com.bemacro.git.application.service.AbstractScmIntegrationService;
import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.PullRequestResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryVerificationResponse;
import com.bemacro.git.presentation.dto.scm.TokenValidationResponse;
import com.bemacro.http.client.EnrichmentExecutor;
import com.bemacro.http.engine.FetchContext;
import com.bemacro.http.engine.IntegrationEngine;
import com.bemacro.http.client.HeaderFactories;
import com.bemacro.http.client.IntegrationHttpClient;
import com.bemacro.http.parser.JsonResponseParser;
import com.bemacro.http.model.TestConnectionRequest;
import com.bemacro.http.model.TestConnectionResponse;
import com.fasterxml.jackson.databind.JsonNode;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import com.bemacro.exception.BusinessException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service("azure")
@Slf4j
public class AzureScmService extends AbstractScmIntegrationService {

    private static final String PLATFORM_NAME = "Azure DevOps";
    private static final String ACCOUNTS_URL = "https://app.vssps.visualstudio.com/_apis/accounts?api-version=7.1";
    private static final Pattern AZURE_URL_PATTERN_1 = Pattern.compile("dev\\.azure\\.com/([^/]+)/([^/]+)/_git/([^/]+?)(?:\\.git)?/?$");
    private static final Pattern AZURE_URL_PATTERN_2 = Pattern.compile("([^/]+)\\.visualstudio\\.com/([^/]+)/_git/([^/]+?)(?:\\.git)?/?$");

    private final IntegrationEngine engine;
    private final EnrichmentExecutor enrichmentExecutor;

    public AzureScmService(IntegrationHttpClient httpClient,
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
        return HeaderFactories.basicAuth(token);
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
        HttpHeaders headers = createAuthHeaders(token);
        String url = ACCOUNTS_URL + "&memberId=" + validation.username();

        return enrichmentExecutor.fetchSoftly("fetch Azure DevOps organizations", () -> {
            List<OrganizationResponse> organizations = new ArrayList<>();
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode accounts = root.get("value");
            if (accounts != null && accounts.isArray()) {
                for (JsonNode accountNode : accounts) {
                    organizations.add(AzureMappers.toOrganization(accountNode, jsonParser));
                }
            }
            return organizations;
        }, List.of());
    }

    @Override
    @CircuitBreaker(name = "azure", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String personalAccessToken = request.getCredentials().get("personalAccessToken");
        try {
            String url = AzureDevOpsEndpoint.PROFILE.toUrl(null);
            HttpHeaders headers = HeaderFactories.basicAuth(personalAccessToken);
            String response = httpClient.get(url, headers);
            JsonNode profileNode = jsonParser.parse(response);
            String displayName = jsonParser.getString(profileNode, "displayName");
            String emailAddress = jsonParser.getString(profileNode, "emailAddress", "");

            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(displayName)
                    .message("Successfully connected to Azure DevOps as " + displayName)
                    .build();
        } catch (BusinessException e) {
            log.error("Azure DevOps connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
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

        FetchContext ctx = FetchContext.of(token, organization + "/" + project + "/" + repositoryId);
        return engine.fetch(AzurePolicies.pullRequests(organization, project, repositoryId), ctx);
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal) {
        List<RepositoryResponse> allRepos = new ArrayList<>();
        HttpHeaders headers = createAuthHeaders(token);

        List<ProjectInfo> projects = listProjects(token, organization);
        for (ProjectInfo project : projects) {
            List<RepositoryResponse> repos = enrichmentExecutor.fetchSoftly(
                    "fetch repositories for project " + project.name() + " in organization " + organization, () -> {
                String url = AzureDevOpsEndpoint.REPOSITORIES.toUrl(null)
                        .replace("{organization}", organization)
                        .replace("{project}", project.name());
                String response = httpClient.get(url, headers);
                JsonNode root = jsonParser.parse(response);
                JsonNode repoArray = root.get("value");
                List<RepositoryResponse> repositories = new ArrayList<>();
                if (repoArray != null && repoArray.isArray()) {
                    for (JsonNode repoNode : repoArray) {
                        repositories.add(AzureMappers.toRepository(repoNode, jsonParser, organization, project.name()));
                    }
                }
                return repositories;
            }, List.of());
            allRepos.addAll(repos);
        }

        return allRepos;
    }

    @Override
    public List<RepositoryResponse> searchRepositories(String token, String orgId, String query, boolean isPersonal) {
        return listRepositories(token, orgId, isPersonal);
    }

    @Override
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        Matcher matcher = AZURE_URL_PATTERN_1.matcher(repositoryUrl);
        if (!matcher.find()) {
            matcher = AZURE_URL_PATTERN_2.matcher(repositoryUrl);
        }
        if (!matcher.find()) {
            return RepositoryVerificationResponse.failure("Invalid Azure DevOps repository URL format");
        }

        String organization = matcher.group(1);
        String project = matcher.group(2);
        String repoName = matcher.group(3);
        HttpHeaders headers = createAuthHeaders(token);
        String url = AzureDevOpsEndpoint.REPO.toUrl(null)
                .replace("{organization}", organization)
                .replace("{project}", project)
                .replace("{repositoryName}", repoName);

        try {
            String response = httpClient.get(url, headers);
            JsonNode repoNode = jsonParser.parse(response);
            String name = repoNode.get("name").asText();
            String fullName = organization + "/" + project + "/" + name;
            String defaultBranch = jsonParser.getString(repoNode, "defaultBranch");
            if (defaultBranch != null && defaultBranch.startsWith("refs/heads/")) {
                defaultBranch = defaultBranch.substring("refs/heads/".length());
            }

            return RepositoryVerificationResponse.success(
                    "AZURE_DEVOPS", organization, name, fullName,
                    defaultBranch != null ? defaultBranch : "main", true);
        } catch (BusinessException e) {
            log.error("Failed to verify Azure DevOps repository: {} - {}", repositoryUrl, e.getMessage());
            return RepositoryVerificationResponse.failure(
                    "Repository not found or token lacks access: " + e.getMessage());
        }
    }

    private List<ProjectInfo> listProjects(String token, String organization) {
        HttpHeaders headers = createAuthHeaders(token);
        String url = AzureDevOpsEndpoint.PROJECTS.toUrl(null).replace("{organization}", organization);

        return enrichmentExecutor.fetchSoftly("fetch projects for organization " + organization, () -> {
            List<ProjectInfo> projects = new ArrayList<>();
            String response = httpClient.get(url, headers);
            JsonNode root = jsonParser.parse(response);
            JsonNode projectsArray = root.get("value");
            if (projectsArray != null && projectsArray.isArray()) {
                for (JsonNode projectNode : projectsArray) {
                    projects.add(new ProjectInfo(
                            projectNode.get("id").asText(),
                            projectNode.get("name").asText()));
                }
            }
            return projects;
        }, List.of());
    }

    private record ProjectInfo(String id, String name) {
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        return handleTestConnectionFallback(request, t);
    }
}