package com.bemacro.integration.core.application.service;

import com.bemacro.integration.core.presentation.model.TestConnectionResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
@Slf4j
public class IntegrationExceptionHelper {

    public <T> T executeWithFallback(String operation, Supplier<T> action, Supplier<T> fallback) {
        try {
            return action.get();
        } catch (Exception e) {
            log.error("Failed to {}: {}", operation, e.getMessage(), e);
            return fallback.get();
        }
    }

    public <T> T executeOrThrow(String operation, Supplier<T> action) {
        try {
            return action.get();
        } catch (Exception e) {
            log.error("Failed to {}: {}", operation, e.getMessage(), e);
            throw new IntegrationOperationException(operation, e);
        }
    }

    public TestConnectionResponse connectionFailed(String platform, Exception e) {
        log.error("{} connection test failed", platform, e);
        return TestConnectionResponse.builder()
                .connected(false)
                .message("Connection failed: " + e.getMessage())
                .build();
    }

    public TestConnectionResponse connectionSuccess(String username) {
        return TestConnectionResponse.builder()
                .connected(true)
                .username(username)
                .message("Connection successful")
                .build();
    }

    public static class IntegrationOperationException extends RuntimeException {
        private final String operation;

        public IntegrationOperationException(String operation, Throwable cause) {
            super("Integration operation failed: " + operation, cause);
            this.operation = operation;
        }

        public String getOperation() {
            return operation;
        }
    }
}
