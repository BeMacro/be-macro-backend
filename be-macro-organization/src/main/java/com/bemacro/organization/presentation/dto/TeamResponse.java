package com.bemacro.organization.presentation.dto;

import java.util.Set;
import java.util.UUID;

public record TeamResponse(
    UUID id,
    UUID organizationId,
    String name,
    String slug,
    OrganizationLevelResponse level,
    UUID parentTeamId,
    Integer depthLevel,
    Boolean isExternal,
    String vendorName,
    Set<TeamResponse> children
) {}
