package com.bemacro.integration.bitbucket.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.bitbucket.application.handler.ConnectionHandler;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Bitbucket integration service.
 * Registered as "bitbucket" for IntegrationAdapterRegistry.
 */
@Service("bitbucket")
@RequiredArgsConstructor
@Slf4j
public class BitbucketService implements IntegrationAdapter {

    private final ConnectionHandler connectionHandler;

    @Override
    @CircuitBreaker(name = "bitbucket", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Bitbucket connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("Bitbucket circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Bitbucket service is temporarily unavailable");
    }
}
