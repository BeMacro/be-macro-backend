package com.bemacro.organization.presentation.dto;

import java.util.UUID;

public record TeamGroupMemberResponse(
    UUID id,
    UUID groupId,
    UUID teamId,
    String groupName,
    String teamName
) {}