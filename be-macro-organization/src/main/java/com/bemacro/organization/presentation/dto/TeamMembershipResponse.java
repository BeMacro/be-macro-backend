package com.bemacro.organization.presentation.dto;

import com.bemacro.organization.domain.enums.TeamRole;
import java.util.UUID;

public record TeamMembershipResponse(
    UUID id,
    UUID teamId,
    String teamName,
    UUID userId,
    String userEmail,
    String userFullName,
    TeamRole role,
    Boolean isPrimary
) {}
