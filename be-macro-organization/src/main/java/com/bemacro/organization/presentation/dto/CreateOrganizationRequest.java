package com.bemacro.organization.presentation.dto;

import java.util.List;
import java.util.UUID;

public record CreateOrganizationRequest(
    String name,
    String slug,
    String type,
    String description,
    UUID createdBy,
    List<String> levelNames
) {}
