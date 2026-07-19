package com.bemacro.http.client;

import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.time.Duration;
import java.util.Objects;

/**
 * Common HTTP client for all integrations.
 * Handles authentication, error handling, and logging.
 */
@Slf4j
@Component
public class IntegrationHttpClient {

    private final RestTemplate restTemplate;

    public IntegrationHttpClient(RestTemplateBuilder restTemplateBuilder, IntegrationHttpClientConfiguration config) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofMillis(config.getConnectTimeoutMillis()))
                .setReadTimeout(Duration.ofMillis(config.getReadTimeoutMillis()))
                .build();
    }

    /**
     * Execute GET request with bearer token authentication.
     */
    public String get(String url, String token) {
        return execute(url, HttpMethod.GET, null, createBearerHeaders(token));
    }

    /**
     * Execute GET request with custom headers.
     */
    public String get(String url, HttpHeaders headers) {
        return execute(url, HttpMethod.GET, null, headers);
    }

    /**
     * Execute POST request with bearer token authentication.
     */
    public String post(String url, Object body, String token) {
        return execute(url, HttpMethod.POST, body, createBearerHeaders(token));
    }

    /**
     * Execute POST request with custom headers.
     */
    public String post(String url, Object body, HttpHeaders headers) {
        return execute(url, HttpMethod.POST, body, headers);
    }

    /**
     * Create headers with Bearer token.
     */
    public HttpHeaders createBearerHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    /**
     * Create headers with Basic auth token (for GitLab/Bitbucket).
     */
    public HttpHeaders createTokenHeaders(String headerName, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(headerName, token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private String execute(String url, HttpMethod method, Object body, HttpHeaders headers) {
        log.debug("Executing {} request to: {}", method, url);

        try {
            HttpEntity<?> entity = Objects.nonNull(body) ? new HttpEntity<>(body, headers) : new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(URI.create(url), method, entity, String.class);

            log.debug("Response status: {}", response.getStatusCode());
            return response.getBody();

        } catch (HttpClientErrorException e) {
            log.error("Client error calling {}: {} - {}", url, e.getStatusCode(), e.getResponseBodyAsString());
            throw mapToBusinessException(e);
        } catch (HttpServerErrorException e) {
            log.error("Server error calling {}: {} - {}", url, e.getStatusCode(), e.getResponseBodyAsString());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Integration server error: " + e.getMessage());
        } catch (ResourceAccessException e) {
            log.error("Connection error calling {}: {}", url, e.getMessage());
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Cannot connect to integration: " + e.getMessage());
        }
    }

    private BusinessException mapToBusinessException(HttpClientErrorException e) {
        return switch (e.getStatusCode().value()) {
            case 401 -> new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid credentials");
            case 403 -> new BusinessException(ErrorCode.FORBIDDEN, "Access denied");
            case 404 -> new BusinessException(ErrorCode.NOT_FOUND, "Resource not found");
            default -> new BusinessException(ErrorCode.VALIDATION_ERROR, "Request failed: " + e.getMessage());
        };
    }
}