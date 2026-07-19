package com.bemacro.access.domain.entity;

import com.bemacro.access.domain.enums.RoleStatus;
import com.bemacro.access.domain.valueobject.ModuleScope;
import com.bemacro.access.domain.valueobject.VisibilityScope;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
public class Role {

    private UUID id;

    private UUID organizationId;

    private String name;

    private String description;

    private boolean systemRole;

    private RoleStatus status = RoleStatus.ACTIVE;

    private List<Capability> capabilities;

    private Integer hierarchyScopeMin;

    private Integer hierarchyScopeMax;

    private VisibilityScope visibilityScope = VisibilityScope.DESCENDANTS;

    private Set<ModuleScope> moduleScopes;

    private String conditionTree;
}
