package com.bemacro.access.presentation.request;

import java.util.UUID;

public record AuthorizationRequest(
    String capabilityKey,
    UUID userId,
    UUID organizationId,
    UUID teamId,
    String moduleType
) {}
