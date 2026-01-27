package com.bemacro.ai.model;

import lombok.Builder;
import java.time.Instant;
import java.util.Map;

/**
 * Represents a single AI interaction/chat event.
 */
@Builder
public record AiInteractionResponse(
    String id,
    String externalId,
    Instant timestamp,
    String model,
    String conversationId,
    AiUserResponse user,
    AiUsageResponse usage,
    long durationMs,
    String type, // e.g. "chat", "completion", "code-assist"
    Map<String, Object> rawData,
    Map<String, Object> providerSpecificMetadata
) {}
