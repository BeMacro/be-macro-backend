package com.bemacro.organization.infrastructure.adapter.persistence.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "organization_levels")
@Getter
@Setter
public class OrganizationLevelJpaEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "org_id", nullable = false)
    private OrganizationJpaEntity organization;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "level_index", nullable = false)
    private Integer levelIndex;

    @Column(name = "description")
    private String description;
}
