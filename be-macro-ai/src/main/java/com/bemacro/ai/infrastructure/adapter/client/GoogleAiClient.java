package com.bemacro.ai.infrastructure.adapter.client;

import com.bemacro.ai.model.AiInteractionResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Feign client to communicate with Google Integration module.
 * Although currently in the same monolith, this interface decouples the logic.
 */
@FeignClient(name = "be-macro-integration-google", url = "${application.server.url:http://localhost:8080}")
public interface GoogleAiClient {

    @PostMapping("/api/v1/integrations/google/fetch-interactions")
    List<AiInteractionResponse> fetchInteractions(
            @RequestParam("datasourceId") UUID datasourceId,
            @RequestParam("since") Instant since,
            @RequestParam("until") Instant until
    );
}
