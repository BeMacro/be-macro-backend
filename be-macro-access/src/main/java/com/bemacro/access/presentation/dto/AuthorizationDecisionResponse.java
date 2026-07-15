package com.bemacro.access.presentation.dto;

import java.util.UUID;

public record AuthorizationDecisionResponse(
    boolean allowed,
    String matchedRoleName,
    String matchedScope,
    UUID inheritedFromTeamId,
    String reason
) {}
