package com.bemacro.integration.google.application.service;

import com.bemacro.ai.model.AiInteractionResponse;
import com.bemacro.ai.model.AiUsageResponse;
import com.bemacro.ai.model.AiUserResponse;
import com.bemacro.integration.core.client.DatasourceServiceClient;
import com.bemacro.integration.core.http.IntegrationHttpClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Google integration service.
 * Handles Gemini and other Google AI interactions.
 */
@Service("google")
@RequiredArgsConstructor
@Slf4j
public class GoogleIntegrationService {

    private final IntegrationHttpClient httpClient;
    private final DatasourceServiceClient datasourceClient;

    /**
     * Fetches AI interactions (logs) from Google.
     * Looks up credentials via Feign before calling Google.
     */
    public List<AiInteractionResponse> fetchAiInteractions(UUID datasourceId, Instant since, Instant until) {
        log.info("Fetching Google Gemini interactions for datasource {} from {} to {}", datasourceId, since, until);

        // 1. Fetch credentials via Feign
        Map<String, String> credentials = datasourceClient.getDatasourceCredentials(datasourceId);
        String token = credentials.get("token");

        if (token == null) {
            log.error("No token found for datasource {}", datasourceId);
            return new ArrayList<>();
        }

        // 2. Mock Google API Call (Real implementation would use token)
        return generateMockInteractions(datasourceId);
    }

    private List<AiInteractionResponse> generateMockInteractions(UUID datasourceId) {
        List<AiInteractionResponse> interactions = new ArrayList<>();

        interactions.add(AiInteractionResponse.builder()
            .id(UUID.randomUUID().toString())
            .externalId("evt_" + UUID.randomUUID())
            .timestamp(Instant.now().minusSeconds(3600))
            .model("gemini-1.5-pro")
            .conversationId("conv_" + UUID.randomUUID())
            .user(AiUserResponse.builder().id("u1").name("Alice Developer").email("alice@company.com").build())
            .usage(AiUsageResponse.builder().promptTokens(150).completionTokens(300).totalTokens(450).build())
            .durationMs(2300)
            .type("chat")
            .rawData(Map.of(
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", "Hello Gemini")))),
                "generationConfig", Map.of("temperature", 0.9)
            ))
            .providerSpecificMetadata(Map.of(
                "safetyRatings", List.of(Map.of("category", "HARM_CATEGORY_HATE_SPEECH", "probability", "NEGLIGIBLE")),
                "finishReason", "STOP"
            ))
            .build());

        return interactions;
    }
}
