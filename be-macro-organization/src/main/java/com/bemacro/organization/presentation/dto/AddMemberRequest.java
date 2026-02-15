package com.bemacro.organization.presentation.dto;

import com.bemacro.organization.domain.enums.TeamRole;
import java.util.UUID;

public record AddMemberRequest(
    UUID userId,
    TeamRole role,
    Boolean isPrimary
) {}
