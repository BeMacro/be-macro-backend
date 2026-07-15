package com.bemacro.access.infrastructure.adapter.persistence.entity;

import com.bemacro.common.enums.EntityStatus;
import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "authorization_policy_sets",
       uniqueConstraints = @UniqueConstraint(columnNames = {"org_id", "name"}))
@Getter
@Setter
public class AuthorizationPolicySetJpaEntity extends BaseEntity {

    @Column(name = "org_id", nullable = false)
    private UUID organizationId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "combining_algorithm", nullable = false)
    private String combiningAlgorithm = "DENY_OVERRIDES";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private EntityStatus status = EntityStatus.ACTIVE;
}
