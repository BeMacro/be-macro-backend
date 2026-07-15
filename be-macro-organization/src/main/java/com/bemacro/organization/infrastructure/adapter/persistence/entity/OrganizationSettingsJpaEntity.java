package com.bemacro.organization.infrastructure.adapter.persistence.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "organization_settings")
@Getter
@Setter
public class OrganizationSettingsJpaEntity extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false, unique = true)
    private OrganizationJpaEntity organization;

    @Column(name = "max_hierarchy_depth")
    private Integer maxHierarchyDepth = 5;

    @Column(name = "enforce_hierarchy_order")
    private Boolean enforceHierarchyOrder = true;

    @Column(name = "require_role_for_team_lead")
    private Boolean requireRoleForTeamLead = true;

    @Column(name = "default_team_lead_role_name")
    private String defaultTeamLeadRoleName = "Team Lead";

    @Column(name = "default_manager_role_name")
    private String defaultManagerRoleName = "Team Manager";

    @Column(name = "allow_custom_roles")
    private Boolean allowCustomRoles = true;

    @Column(name = "max_custom_roles")
    private Integer maxCustomRoles = 20;
}