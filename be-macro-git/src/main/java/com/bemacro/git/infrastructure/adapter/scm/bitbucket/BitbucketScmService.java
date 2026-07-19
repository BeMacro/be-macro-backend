package com.bemacro.git.infrastructure.adapter.scm.bitbucket;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.git.application.service.AbstractScmIntegrationService;
import com.bemacro.git.presentation.dto.scm.OrganizationResponse;
import com.bemacro.git.presentation.dto.scm.PullRequestResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryResponse;
import com.bemacro.git.presentation.dto.scm.RepositoryVerificationResponse;
import com.bemacro.git.presentation.dto.scm.TokenValidationResponse;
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
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.io.IOException;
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
        } catch (BusinessException e) {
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
        } catch (BusinessException e) {
            log.error("Failed to verify Bitbucket repository: {} - {}", repositoryUrl, e.getMessage());
            return RepositoryVerificationResponse.failure(
                    "Repository not found or token lacks access: " + e.getMessage());
        }
    }

    private HttpHeaders createBitbucketAuthHeaders(Map<String, String> credentials) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String apiToken = credentials.get("token");
        if (StringUtils.isNotBlank(apiToken)) {
            headers.setBearerAuth(apiToken);
            return headers;
        }

        String username = credentials.get("username");
        String appPassword = credentials.get("appPassword");
        if (username != null && appPassword != null) {
            String auth = username + ":" + appPassword;
            byte[] encodedAuth = Base64.getEncoder().encode(auth.getBytes(StandardCharsets.UTF_8));
            headers.set("Authorization", "Basic " + new String(encodedAuth));
            return headers;
        }

        throw new BusinessException(ErrorCode.BAD_REQUEST,
                "Either 'token' (API token) or 'username'+'appPassword' must be provided");
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        return handleTestConnectionFallback(request, t);
    }
}