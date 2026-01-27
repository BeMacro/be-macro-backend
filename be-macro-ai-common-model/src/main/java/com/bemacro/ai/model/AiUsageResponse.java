package com.bemacro.ai.model;

import lombok.Builder;

/**
 * Represents token usage in an AI interaction.
 */
@Builder
public record AiUsageResponse(
    int promptTokens,
    int completionTokens,
    int totalTokens
) {}
