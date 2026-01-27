package com.bemacro.ai.application.port.output;

import com.bemacro.ai.model.AiInteractionResponse;
import com.bemacro.datasource.model.enums.IntegrationType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AiIntegrationPort {
    List<AiInteractionResponse> fetchInteractions(UUID datasourceId, IntegrationType type, Instant since, Instant until);
}
