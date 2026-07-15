package com.bemacro.organization.presentation.dto;

import java.time.Instant;
import java.util.UUID;

public record MembershipResponse(
    UUID id,
    UUID organizationId,
    UUID userId,
    String roleCode,
    String workforceType,
    String status,
    Instant joinedAt
) {}
