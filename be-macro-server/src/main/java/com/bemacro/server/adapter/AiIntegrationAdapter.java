package com.bemacro.server.adapter;

import com.bemacro.ai.application.port.output.AiIntegrationPort;
import com.bemacro.integration.core.model.AiInteractionResponse;
import com.bemacro.integration.google.application.service.GoogleIntegrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiIntegrationAdapter implements AiIntegrationPort {

    private final GoogleIntegrationService googleService;

    @Override
    public List<AiInteractionResponse> fetchInteractions(String token, String platform, Instant since, Instant until) {
        log.info("Fetching AI interactions for platform: {}", platform);

        // Map platform string (IntegrationType.name()) to service
        if (platform.toUpperCase().contains("GOOGLE")) {
             return googleService.fetchAiInteractions(token, since, until);
        }

        log.warn("Unknown AI platform: {}", platform);
        return new ArrayList<>();
    }
}
