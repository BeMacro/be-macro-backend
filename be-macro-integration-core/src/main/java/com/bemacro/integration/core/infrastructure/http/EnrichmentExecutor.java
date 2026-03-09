package com.bemacro.integration.core.infrastructure.http;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Executes secondary API calls (enrichments) with soft-fail semantics.
 * If an enrichment fails, a fallback value is returned instead of propagating the error.
 * This prevents a single failed detail-fetch from breaking the entire collection.
 */
@Slf4j
@Component
public class EnrichmentExecutor {

    /**
     * Execute an enrichment call with soft-fail.
     * On failure, logs a warning and returns the fallback value.
     *
     * @param stepName human-readable name for logging
     * @param fetcher  the enrichment call to execute
     * @param fallback value to return on failure
     * @param <T>      return type
     * @return fetcher result on success, fallback on failure
     */
    public <T> T fetchSoftly(String stepName, Supplier<T> fetcher, T fallback) {
        try {
            return fetcher.get();
        } catch (Exception e) {
            log.warn("Enrichment '{}' failed, using fallback: {}", stepName, e.getMessage());
            return fallback;
        }
    }
}
