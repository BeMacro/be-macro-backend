package com.bemacro.access.presentation.request;

import java.util.UUID;

public record CreateRoleAssignmentRequest(
    UUID roleId,
    String principalType,
    UUID principalId,
    String scopeType,
    UUID scopeId,
    UUID grantedBy
) {}
