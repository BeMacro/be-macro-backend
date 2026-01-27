package com.bemacro.integration.google.presentation.controller;

import com.bemacro.ai.model.AiInteractionResponse;
import com.bemacro.integration.google.application.service.GoogleIntegrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/integrations/google")
@RequiredArgsConstructor
@Slf4j
public class GoogleIntegrationController {

    private final GoogleIntegrationService googleService;

    @PostMapping("/fetch-interactions")
    public List<AiInteractionResponse> fetchInteractions(
            @RequestParam("datasourceId") UUID datasourceId,
            @RequestParam("since") Instant since,
            @RequestParam("until") Instant until) {

        log.info("Received request to fetch Google interactions for datasource: {}", datasourceId);
        return googleService.fetchAiInteractions(datasourceId, since, until);
    }
}
