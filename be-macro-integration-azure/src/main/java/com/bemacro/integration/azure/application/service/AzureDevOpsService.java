package com.bemacro.integration.azure.application.service;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.model.TestConnectionRequest;
import com.bemacro.integration.core.model.TestConnectionResponse;
import com.bemacro.integration.azure.application.handler.ConnectionHandler;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Azure DevOps integration service.
 * Registered as "azure" for IntegrationAdapterRegistry.
 */
@Service("azure")
@RequiredArgsConstructor
@Slf4j
public class AzureDevOpsService implements IntegrationAdapter {

    private final ConnectionHandler connectionHandler;

    @Override
    @CircuitBreaker(name = "azure", fallbackMethod = "testConnectionFallback")
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        log.debug("Testing Azure DevOps connection for URL: {}", request.getUrl());
        return connectionHandler.testConnection(request);
    }

    public TestConnectionResponse testConnectionFallback(TestConnectionRequest request, Throwable t) {
        log.error("Azure DevOps circuit breaker triggered", t);
        throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Azure DevOps service is temporarily unavailable");
    }
}
