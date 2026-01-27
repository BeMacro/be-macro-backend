package com.bemacro.ai.application.port.output;

import com.bemacro.integration.core.model.AiInteractionResponse;
import java.time.Instant;
import java.util.List;

public interface AiIntegrationPort {
    List<AiInteractionResponse> fetchInteractions(String token, String platform, Instant since, Instant until);
}
