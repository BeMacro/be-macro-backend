package com.bemacro.integration.github.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.github.application.handler.ConnectionHandler;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * GitHub integration service.
 * Registered as "github" for IntegrationAdapterRegistry.
 */
@Service("github")
@RequiredArgsConstructor
@Slf4j
public class GitHubService implements IntegrationAdapter {

    private final ConnectionHandler connectionHandler;

    @Override
    @CircuitBreaker(name = "github", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing GitHub connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("GitHub circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "GitHub service is temporarily unavailable");
    }
}
