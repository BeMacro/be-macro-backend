package com.bemacro.access.infrastructure.adapter.persistence.entity;

import com.bemacro.access.domain.enums.CapabilityStatus;
import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "capabilities")
@Getter
@Setter
public class CapabilityJpaEntity extends BaseEntity {

    @Column(name = "key", nullable = false, unique = true)
    private String key;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "resource_type", nullable = false)
    private String resourceType;

    @Column(name = "action", nullable = false)
    private String action;

    @Column(name = "description", length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private CapabilityStatus status = CapabilityStatus.ACTIVE;
}

