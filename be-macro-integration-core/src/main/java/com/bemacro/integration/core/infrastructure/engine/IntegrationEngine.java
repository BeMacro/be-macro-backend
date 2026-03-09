package com.bemacro.integration.core.infrastructure.engine;

import com.bemacro.integration.core.infrastructure.http.EnrichmentExecutor;
import com.bemacro.integration.core.infrastructure.http.IntegrationHttpClient;
import com.bemacro.integration.core.infrastructure.parser.JsonResponseParser;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Single generic engine that fetches paginated data from any integration API.
 * Replaces all per-platform handler classes with a unified fetch mechanism
 * driven by declarative {@link FetchPolicy} definitions.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class IntegrationEngine {

    private final IntegrationHttpClient httpClient;
    private final JsonResponseParser jsonParser;
    private final EnrichmentExecutor enrichmentExecutor;

    /**
     * Fetch all items from a paginated API using the given policy.
     *
     * @param policy  declarative fetch definition
     * @param context credentials, project info, and extra parameters
     * @param <T>     mapped domain type
     * @return accumulated list of all fetched items
     */
    public <T> List<T> fetch(FetchPolicy<T> policy, FetchContext context) {
        FetchContext enrichedContext = context.withMotor(httpClient, jsonParser, enrichmentExecutor);
        HttpHeaders headers = policy.headerFactory().apply(enrichedContext);

        return switch (policy.pagination()) {
            case PAGE -> fetchPageBased(policy, enrichedContext, headers);
            case CURSOR -> fetchCursorBased(policy, enrichedContext, headers);
            case OFFSET -> fetchOffsetBased(policy, enrichedContext, headers);
        };
    }

    // ==================== PAGE-based pagination ====================

    private <T> List<T> fetchPageBased(FetchPolicy<T> policy, FetchContext context, HttpHeaders headers) {
        List<T> results = new ArrayList<>();
        int page = 1;

        while (true) {
            String baseUrl = policy.urlBuilder().apply(context);
            String url = appendQueryParam(baseUrl, "page", String.valueOf(page));

            List<JsonNode> items = fetchAndParseItems(url, headers, policy.arrayField());
            if (items.isEmpty()) {
                break;
            }

            boolean stopped = mapAndAccumulate(items, policy, context, results);
            if (stopped || items.size() < policy.pageSize()) {
                break;
            }

            page++;
        }

        return results;
    }

    // ==================== CURSOR-based pagination ====================

    private <T> List<T> fetchCursorBased(FetchPolicy<T> policy, FetchContext context, HttpHeaders headers) {
        List<T> results = new ArrayList<>();
        String url = policy.urlBuilder().apply(context);

        while (url != null) {
            String response = executeGet(url, headers);
            if (response == null) {
                break;
            }

            JsonNode root = jsonParser.parse(response);
            List<JsonNode> items = extractItems(root, policy.arrayField());
            if (items.isEmpty()) {
                break;
            }

            boolean stopped = mapAndAccumulate(items, policy, context, results);
            if (stopped) {
                break;
            }

            // Extract next cursor URL
            url = extractCursorUrl(root, policy.cursorField());
        }

        return results;
    }

    // ==================== OFFSET-based pagination ====================

    private <T> List<T> fetchOffsetBased(FetchPolicy<T> policy, FetchContext context, HttpHeaders headers) {
        List<T> results = new ArrayList<>();
        int skip = 0;

        while (true) {
            String baseUrl = policy.urlBuilder().apply(context);
            String url = appendQueryParam(baseUrl, "$skip", String.valueOf(skip));

            List<JsonNode> items = fetchAndParseItems(url, headers, policy.arrayField());
            if (items.isEmpty()) {
                break;
            }

            boolean stopped = mapAndAccumulate(items, policy, context, results);
            if (stopped || items.size() < policy.pageSize()) {
                break;
            }

            skip += policy.pageSize();
        }

        return results;
    }

    // ==================== Shared Helpers ====================

    /**
     * Maps JSON items to domain objects and accumulates them.
     *
     * @return true if shouldStop triggered (early termination)
     */
    private <T> boolean mapAndAccumulate(List<JsonNode> items, FetchPolicy<T> policy,
                                          FetchContext context, List<T> results) {
        for (JsonNode item : items) {
            T mapped = policy.mapper().apply(item, context);
            if (mapped == null) {
                continue;
            }

            if (policy.shouldStop() != null && policy.shouldStop().test(mapped, context)) {
                return true;
            }

            results.add(mapped);
        }
        return false;
    }

    private List<JsonNode> fetchAndParseItems(String url, HttpHeaders headers, String arrayField) {
        String response = executeGet(url, headers);
        if (response == null) {
            return Collections.emptyList();
        }
        JsonNode root = jsonParser.parse(response);
        return extractItems(root, arrayField);
    }

    private List<JsonNode> extractItems(JsonNode root, String arrayField) {
        JsonNode arrayNode;
        if (arrayField != null) {
            arrayNode = root.path(arrayField);
        } else {
            arrayNode = root;
        }

        if (!arrayNode.isArray()) {
            return Collections.emptyList();
        }

        List<JsonNode> items = new ArrayList<>();
        arrayNode.forEach(items::add);
        return items;
    }

    private String extractCursorUrl(JsonNode root, String cursorField) {
        if (cursorField == null) {
            return null;
        }
        JsonNode cursorNode = root.path(cursorField);
        if (cursorNode.isMissingNode() || cursorNode.isNull() || cursorNode.asText().isBlank()) {
            return null;
        }
        return cursorNode.asText();
    }

    private String executeGet(String url, HttpHeaders headers) {
        try {
            return httpClient.get(url, headers);
        } catch (Exception e) {
            log.error("Fetch failed for URL: {}", url, e);
            return null;
        }
    }

    private String appendQueryParam(String url, String key, String value) {
        String separator = url.contains("?") ? "&" : "?";
        return url + separator + key + "=" + value;
    }
}
