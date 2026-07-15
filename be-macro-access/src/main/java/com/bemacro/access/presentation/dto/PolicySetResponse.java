package com.bemacro.access.presentation.dto;

import java.util.UUID;

public record PolicySetResponse(
    UUID id,
    UUID organizationId,
    String name,
    String combiningAlgorithm,
    String status
) {}
