package com.bemacro.integration.core.infrastructure.engine;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpHeaders;

import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * Declarative API fetch definition — replaces handler classes.
 *
 * <p>Each policy describes HOW to fetch a specific resource:
 * <ul>
 *   <li>urlBuilder — builds the initial URL from context</li>
 *   <li>pagination — which pagination strategy to use</li>
 *   <li>pageSize — items per page</li>
 *   <li>arrayField — JSON field containing the array (null = root array)</li>
 *   <li>headerFactory — builds auth headers from context</li>
 *   <li>mapper — maps a single JSON item to domain type T</li>
 *   <li>shouldStop — optional early termination (e.g., incremental sync cutoff)</li>
 *   <li>cursorField — response field containing next URL (for CURSOR pagination)</li>
 * </ul>
 *
 * @param <T> the mapped domain type
 */
public record FetchPolicy<T>(
        Function<FetchContext, String> urlBuilder,
        PaginationType pagination,
        int pageSize,
        String arrayField,
        Function<FetchContext, HttpHeaders> headerFactory,
        BiFunction<JsonNode, FetchContext, T> mapper,
        BiPredicate<T, FetchContext> shouldStop,
        String cursorField
) {
}
