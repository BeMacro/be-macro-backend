package com.bemacro.access.presentation.dto;

import com.bemacro.access.domain.valueobject.ModuleScope;
import com.bemacro.access.domain.valueobject.VisibilityScope;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record RoleResponse(
    UUID id,
    UUID organizationId,
    String name,
    String description,
    boolean systemRole,
    String status,
    Integer hierarchyScopeMin,
    Integer hierarchyScopeMax,
    VisibilityScope visibilityScope,
    Set<ModuleScope> moduleScopes,
    String conditionTree,
    List<UUID> capabilityIds
) {}
