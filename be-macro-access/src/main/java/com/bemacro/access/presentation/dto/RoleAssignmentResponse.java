package com.bemacro.access.presentation.dto;

import java.time.Instant;
import java.util.UUID;

public record RoleAssignmentResponse(
    UUID id,
    UUID roleId,
    String principalType,
    UUID principalId,
    String scopeType,
    UUID scopeId,
    UUID grantedBy,
    Instant grantedAt
) {}
