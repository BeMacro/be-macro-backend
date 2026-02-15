package com.bemacro.organization.presentation.dto;

import java.util.UUID;

public record CreateTeamRequest(
    UUID organizationId,
    UUID levelId,
    UUID parentTeamId,
    String name,
    String slug,
    Boolean isExternal,
    String vendorName
) {}
