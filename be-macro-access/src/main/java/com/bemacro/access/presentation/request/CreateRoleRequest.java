package com.bemacro.access.presentation.request;

import com.bemacro.access.domain.valueobject.ModuleScope;
import com.bemacro.access.domain.valueobject.VisibilityScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record CreateRoleRequest(
    @NotBlank String name,
    String description,
    @NotNull UUID organizationId,
    List<UUID> capabilityIds,
    Integer hierarchyScopeMin,
    Integer hierarchyScopeMax,
    VisibilityScope visibilityScope,
    Set<ModuleScope> moduleScopes,
    String conditionTree
) {}
