package com.bemacro.organization.presentation.dto;

public record CreateTeamGroupRequest(
    String name,
    String slug,
    String kind,
    String description
) {}
