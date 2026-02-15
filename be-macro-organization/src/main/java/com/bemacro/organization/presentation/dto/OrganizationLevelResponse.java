package com.bemacro.organization.presentation.dto;

import java.util.UUID;

public record OrganizationLevelResponse(
    UUID id,
    String name,
    Integer levelIndex,
    String description
) {}
