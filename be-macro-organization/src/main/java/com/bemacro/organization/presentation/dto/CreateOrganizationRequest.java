package com.bemacro.organization.presentation.dto;

import java.util.UUID;

public record CreateOrganizationRequest(
    String name,
    java.util.List<String> levelNames
) {}
