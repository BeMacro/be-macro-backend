package com.bemacro.access.presentation.request;

import com.bemacro.access.domain.valueobject.ModuleScope;
import com.bemacro.access.domain.valueobject.VisibilityScope;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record CreateRoleRequest(
    String name,
    String description,
    UUID organizationId,
    List<UUID> capabilityIds,
    Integer hierarchyScopeMin,
    Integer hierarchyScopeMax,
    VisibilityScope visibilityScope,
    Set<ModuleScope> moduleScopes,
    String conditionTree
) {}
