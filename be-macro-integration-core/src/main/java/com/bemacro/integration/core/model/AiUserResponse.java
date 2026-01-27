package com.bemacro.integration.core.model;

import lombok.Builder;

/**
 * Represents a user involved in an AI interaction.
 */
@Builder
public record AiUserResponse(
    String id,
    String name,
    String email
) {}
