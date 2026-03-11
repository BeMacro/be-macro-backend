package com.bemacro.integration.scm.bitbucket;

import com.bemacro.integration.core.application.service.AbstractScmIntegrationService;
import com.bemacro.integration.core.domain.exception.IntegrationErrorCode;
import com.bemacro.integration.core.domain.exception.IntegrationException;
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
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service("bitbucket")
@Slf4j
public class BitbucketScmService extends AbstractScmIntegrationService {

    private static final String PLATFORM_NAME = "Bitbucket";
    private static final Pattern BITBUCKET_URL_PATTERN = Pattern.compile("bitbucket\\.org[/:]([^/]+)/([^/]+?)(?:\\.git)?/?$");

    private final IntegrationEngine engine;

    public BitbucketScmService(IntegrationHttpClient httpClient,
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
        return HeaderFactories.bearer(token);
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
                null,
                jsonParser.getString(root.path("links").path("avatar"), "href"));
    }

    @Override
    protected List<OrganizationResponse> doListOrganizations(String token, TokenValidationResponse validation) {
        FetchContext ctx = FetchContext.of(token, null);
        return engine.fetch(BitbucketPolicies.workspaces(), ctx);
    }

    // ==================== Interface Implementations ====================

    @Override
    @CircuitBreaker(name = "bitbucket", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        Map<String, String> credentials = request.getCredentials();
        String baseUrl = request.getUrl();
        try {
            String url = BitbucketEndpoint.USER.toUrl(baseUrl);
            HttpHeaders headers = createBitbucketAuthHeaders(credentials);
            String response = httpClient.get(url, headers);
            JsonNode userNode = jsonParser.parse(response);
            String displayName = jsonParser.getString(userNode, "display_name");
            String username = jsonParser.getString(userNode, "username", displayName);

            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(username)
                    .message("Successfully connected to Bitbucket as " + displayName)
                    .build();
        } catch (Exception e) {
            log.error("Bitbucket connection test failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }

    @Override
    public List<PullRequestResponse> fetchPullRequests(String token, String owner, String repo, String state) {
        FetchContext ctx = FetchContext.of(token, owner + "/" + repo);
        return engine.fetch(BitbucketPolicies.pullRequests(owner, repo), ctx);
    }

    @Override
    public List<RepositoryResponse> listRepositories(String token, String organization, boolean isPersonal) {
        FetchContext ctx = FetchContext.of(token, organization);
        return engine.fetch(BitbucketPolicies.repositories(organization), ctx);
    }

    @Override
    public List<RepositoryResponse> searchRepositories(String token, String orgId, String query, boolean isPersonal) {
        return listRepositories(token, orgId, isPersonal);
    }

    @Override
    public RepositoryVerificationResponse verifyRepository(String token, String repositoryUrl) {
        Matcher matcher = BITBUCKET_URL_PATTERN.matcher(repositoryUrl);
        if (!matcher.find()) {
            return RepositoryVerificationResponse.failure("Invalid Bitbucket repository URL format");
        }

        String workspace = matcher.group(1);
        String repoSlug = matcher.group(2);
        HttpHeaders headers = createAuthHeaders(token);
        String url = BitbucketEndpoint.REPO.toUrl(null, workspace, repoSlug);

        try {
            String response = httpClient.get(url, headers);
            JsonNode repoNode = jsonParser.parse(response);
            String fullName = repoNode.get("full_name").asText();
            String repoName = repoNode.get("name").asText();
            String defaultBranch = jsonParser.getString(repoNode.path("mainbranch"), "name");
            boolean isPrivate = repoNode.get("is_private").asBoolean();

            return RepositoryVerificationResponse.success(
                    "BITBUCKET", workspace, repoName, fullName,
                    defaultBranch != null ? defaultBranch : "main", isPrivate);
        } catch (Exception e) {
            log.error("Failed to verify Bitbucket repository: {} - {}", repositoryUrl, e.getMessage());
            return RepositoryVerificationResponse.failure(
                    "Repository not found or token lacks access: " + e.getMessage());
        }
    }

    // ==================== Auth Helpers ====================

    private HttpHeaders createBitbucketAuthHeaders(Map<String, String> credentials) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Prefer API token (Bearer auth)
        String apiToken = credentials.get("token");
        if (apiToken != null && !apiToken.isBlank()) {
            headers.setBearerAuth(apiToken);
            return headers;
        }

        // Fallback to app password (Basic auth)
        String username = credentials.get("username");
        String appPassword = credentials.get("appPassword");
        if (username != null && appPassword != null) {
            String auth = username + ":" + appPassword;
            byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + new String(encodedAuth));
            return headers;
        }

        throw new IntegrationException(IntegrationErrorCode.INVALID_CREDENTIALS,
                "Either 'token' (API token) or 'username'+'appPassword' must be provided");
    }

    // ==================== Fallback ====================

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        return handleTestConnectionFallback(request, t);
    }
}
