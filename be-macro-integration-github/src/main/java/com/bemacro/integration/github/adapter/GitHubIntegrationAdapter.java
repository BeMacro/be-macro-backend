package com.bemacro.integration.github.adapter;

import com.bemacro.exception.model.ErrorCode;
import com.bemacro.exception.base.BusinessException;
import com.bemacro.integration.datasource.adapter.SCMIntegrationAdapter;
import com.bemacro.integration.datasource.model.IntegrationMetadata;
import com.bemacro.integration.datasource.model.TestConnectionRequest;
import com.bemacro.integration.datasource.model.TestConnectionResponse;
import com.bemacro.integration.github.client.GitHubApiClient;
import com.bemacro.integration.github.model.GitHubUser;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class GitHubIntegrationAdapter implements SCMIntegrationAdapter {

    private final GitHubApiClient gitHubApiClient;

    @Override
    public String getAddonId() {
        return "github";
    }

    @Override
    public IntegrationMetadata getMetadata() {
        return IntegrationMetadata.builder()
                .name("GitHub")
                .type("SCM")
                .requiredCredentials(List.of("token"))
                .supportedFeatures(List.of("REPOSITORIES", "COMMITS", "PULL_REQUESTS"))
                .supportsCloudAndSelfHosted(true)
                .build();
    }

    @Override
    @CircuitBreaker(name = "github", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String token = request.getCredentials().get("token");
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "GitHub Token is required");
        }

        // Ensure token has Bearer prefix if not present (GitHub works with 'token' or
        // 'Bearer')
        // Usually GitHub PAT uses 'token ghp_...' or 'Bearer ghp_...'
        String authHeader = token.startsWith("Bearer ") || token.startsWith("token ")
                ? token
                : "Bearer " + token;

        try {
            GitHubUser user = gitHubApiClient.getCurrentUser(authHeader);
            return TestConnectionResponse.builder()
                    .connected(true)
                    .username(user.getLogin())
                    .message("Successfully connected to GitHub as " + user.getLogin())
                    .build();
        } catch (FeignException.Unauthorized e) {
            throw new BusinessException(ErrorCode.GITHUB_AUTHENTICATION_FAILED, "GitHub authentication failed");
        } catch (FeignException.Forbidden e) {
            // Rate limit or permissions
            throw new BusinessException(ErrorCode.GITHUB_API_ERROR, "GitHub API access forbidden: " + e.getMessage());
        } catch (Exception e) {
            log.error("GitHub connection test failed", e);
            throw new BusinessException(ErrorCode.CONNECTION_TEST_FAILED, "Connection failed: " + e.getMessage());
        }
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("GitHub circuit breaker open or fallback triggered", t);
        throw new BusinessException(ErrorCode.CONNECTION_TEST_FAILED, "GitHub service is temporarily unavailable");
    }

    @Override
    public List<java.util.Map<String, Object>> fetchRepositories(java.util.Map<String, String> credentials) {
        // Stub implementation
        return java.util.Collections.emptyList();
    }
}
