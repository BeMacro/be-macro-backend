package com.bemacro.organization.presentation.dto;

import java.util.UUID;

public record AddMemberRequest(
    UUID userId,
    String roleCode,
    String workforceType
) {}
