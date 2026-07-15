package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class OrganizationSettings {

    private UUID id;

    private Organization organization;

    private Integer maxHierarchyDepth = 5;

    private Boolean enforceHierarchyOrder = true;

    private Boolean requireRoleForTeamLead = true;

    private String defaultTeamLeadRoleName = "Team Lead";

    private String defaultManagerRoleName = "Team Manager";

    private Boolean allowCustomRoles = true;

    private Integer maxCustomRoles = 20;
}