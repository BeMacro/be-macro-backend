package com.bemacro.access.infrastructure.adapter.persistence.entity;

import com.bemacro.access.domain.enums.RoleStatus;
import com.bemacro.access.domain.valueobject.ModuleScope;
import com.bemacro.access.domain.valueobject.VisibilityScope;
import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "roles",
       uniqueConstraints = @UniqueConstraint(columnNames = {"org_id", "name"}))
@Getter
@Setter
public class RoleJpaEntity extends BaseEntity {

    @Column(name = "org_id")
    private UUID organizationId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "system_role", nullable = false)
    private boolean systemRole = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RoleStatus status = RoleStatus.ACTIVE;

    @Column(name = "hierarchy_scope_min")
    private Integer hierarchyScopeMin;

    @Column(name = "hierarchy_scope_max")
    private Integer hierarchyScopeMax;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility_scope")
    private VisibilityScope visibilityScope = VisibilityScope.DESCENDANTS;

    @ElementCollection
    @CollectionTable(name = "role_module_scopes", joinColumns = @JoinColumn(name = "role_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "module_scope")
    private Set<ModuleScope> moduleScopes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "condition_tree", columnDefinition = "jsonb")
    private String conditionTree;
}
