package com.bemacro.ai.infrastructure.adapter.client;

import com.bemacro.ai.application.port.output.AiIntegrationPort;
import com.bemacro.ai.model.AiInteractionResponse;
import com.bemacro.datasource.model.enums.IntegrationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiIntegrationAdapter implements AiIntegrationPort {

    private final GoogleAiClient googleClient;

    @Override
    public List<AiInteractionResponse> fetchInteractions(UUID datasourceId, IntegrationType type, Instant since, Instant until) {
        if (type == IntegrationType.GOOGLE_GEMINI) {
            try {
                return googleClient.fetchInteractions(datasourceId, since, until);
            } catch (Exception e) {
                log.error("Failed to fetch interactions from Google via Feign", e);
                return new ArrayList<>();
            }
        }

        log.warn("Unsupported integration type for AI: {}", type);
        return new ArrayList<>();
    }
}
