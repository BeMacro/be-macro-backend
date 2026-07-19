package com.bemacro.access.presentation.dto;

import java.util.UUID;

public record CapabilityResponse(
    UUID id,
    String key,
    String name,
    String resourceType,
    String action,
    String description,
    String status,
    String moduleScope
) {}
