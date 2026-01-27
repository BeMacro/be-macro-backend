package com.bemacro.integration.google.application.service;

import com.bemacro.integration.core.adapter.IntegrationAdapter;
import com.bemacro.integration.core.model.*;
import com.bemacro.integration.core.http.IntegrationHttpClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.ArrayList;
import java.util.UUID;

/**
 * Google integration service.
 * Handles Gemini and other Google AI interactions.
 */
@Service("google")
@RequiredArgsConstructor
@Slf4j
public class GoogleIntegrationService implements IntegrationAdapter {

    private final IntegrationHttpClient httpClient;

    @Override
    public TestConnectionResponse testConnection(TestConnectionRequest request) {
        String token = request.getCredentials().get("token");
        if (token == null || token.isBlank()) {
             return TestConnectionResponse.builder()
                     .connected(false)
                     .message("API Key is missing")
                     .build();
        }

        try {
            String url = "https://generativelanguage.googleapis.com/v1beta/models?key=" + token;
            // No bearer token needed, key is in URL
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);

            httpClient.get(url, headers);

            return TestConnectionResponse.builder()
                    .connected(true)
                    .message("Connection successful")
                    .build();
        } catch (Exception e) {
            log.error("Google connection failed", e);
            return TestConnectionResponse.builder()
                    .connected(false)
                    .message("Connection failed: " + e.getMessage())
                    .build();
        }
    }

    /**
     * Fetches AI interactions (logs) from Google.
     * Currently returns mock data as Google doesn't provide granular user logs via standard API easily
     * without Admin SDK which requires different setup.
     */
    public List<AiInteractionResponse> fetchAiInteractions(String apiKey, Instant since, Instant until) {
        log.info("Fetching Google Gemini interactions from {} to {}", since, until);

        // Mock data generation
        List<AiInteractionResponse> interactions = new ArrayList<>();

        // Mock 1
        interactions.add(AiInteractionResponse.builder()
            .id(UUID.randomUUID().toString())
            .externalId("evt_" + UUID.randomUUID())
            .timestamp(Instant.now().minusSeconds(3600))
            .model("gemini-1.5-pro")
            .user(AiUserResponse.builder().id("u1").name("Alice Developer").email("alice@company.com").build())
            .usage(AiUsageResponse.builder().promptTokens(150).completionTokens(300).totalTokens(450).build())
            .durationMs(2300)
            .type("chat")
            .build());

        // Mock 2
        interactions.add(AiInteractionResponse.builder()
            .id(UUID.randomUUID().toString())
            .externalId("evt_" + UUID.randomUUID())
            .timestamp(Instant.now().minusSeconds(7200))
            .model("gemini-1.0-pro")
            .user(AiUserResponse.builder().id("u2").name("Bob Engineer").email("bob@company.com").build())
            .usage(AiUsageResponse.builder().promptTokens(50).completionTokens(100).totalTokens(150).build())
            .durationMs(800)
            .type("code-assist")
            .build());

        return interactions;
    }
}
