package com.bemacro.organization.presentation.dto;

import java.util.List;
import java.util.UUID;

public record OrganizationResponse(
    UUID id,
    String name,
    List<OrganizationLevelResponse> levels
) {}
