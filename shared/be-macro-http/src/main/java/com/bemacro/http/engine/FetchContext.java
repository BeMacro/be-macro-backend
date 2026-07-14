package com.bemacro.http.engine;

import com.bemacro.http.client.EnrichmentExecutor;
import com.bemacro.http.client.IntegrationHttpClient;
import com.bemacro.http.parser.JsonResponseParser;

import java.util.Map;

/**
 * Immutable context carried through the fetch pipeline.
 * Contains credentials, project info, and motor references injected by the engine.
 */
public record FetchContext(
        String token,
        String project,
        String baseUrl,
        Map<String, String> extraParams,
        IntegrationHttpClient httpClient,
        JsonResponseParser jsonParser,
        EnrichmentExecutor enrichmentExecutor
) {

    public static FetchContext of(String token, String project) {
        return new FetchContext(token, project, null, Map.of(), null, null, null);
    }

    public static FetchContext of(String token, String project, String baseUrl) {
        return new FetchContext(token, project, baseUrl, Map.of(), null, null, null);
    }

    public static FetchContext of(String token, String project, String baseUrl, Map<String, String> extraParams) {
        return new FetchContext(token, project, baseUrl, extraParams != null ? extraParams : Map.of(), null, null, null);
    }

    /**
     * Returns a new context with motor references injected (called by IntegrationEngine).
     */
    public FetchContext withMotor(IntegrationHttpClient httpClient,
                                  JsonResponseParser jsonParser,
                                  EnrichmentExecutor enrichmentExecutor) {
        return new FetchContext(this.token, this.project, this.baseUrl, this.extraParams,
                httpClient, jsonParser, enrichmentExecutor);
    }
}