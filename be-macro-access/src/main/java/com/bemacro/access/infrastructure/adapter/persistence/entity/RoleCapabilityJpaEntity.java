package com.bemacro.access.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "role_capabilities",
       uniqueConstraints = @UniqueConstraint(columnNames = {"role_id", "capability_id"}))
@Getter
@Setter
public class RoleCapabilityJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "role_id", nullable = false)
    private UUID roleId;

    @Column(name = "capability_id", nullable = false)
    private UUID capabilityId;
}
