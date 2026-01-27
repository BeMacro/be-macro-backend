package com.bemacro.integration.core.model;

import lombok.Builder;
import java.time.Instant;

/**
 * Represents a single AI interaction/chat event.
 */
@Builder
public record AiInteractionResponse(
    String id,
    String externalId,
    Instant timestamp,
    String model,
    AiUserResponse user,
    AiUsageResponse usage,
    long durationMs,
    String type // e.g. "chat", "completion", "code-assist"
) {}
