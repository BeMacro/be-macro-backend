package com.bemacro.organization.presentation.dto;

import java.util.UUID;

public record TeamGroupResponse(
    UUID id,
    String name,
    String slug,
    String kind,
    String description
) {}
