package com.bemacro.organization.presentation.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrganizationResponse(
    UUID id,
    String name,
    String slug,
    String type,
    String status,
    String description,
    UUID createdBy,
    Instant archivedAt,
    List<OrganizationLevelResponse> levels
) {}
