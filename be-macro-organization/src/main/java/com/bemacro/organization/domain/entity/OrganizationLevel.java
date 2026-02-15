package com.bemacro.organization.domain.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "organization_levels")
@Getter
@Setter
public class OrganizationLevel extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "org_id", nullable = false)
    private Organization organization;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "level_index", nullable = false)
    private Integer levelIndex;

    @Column(name = "description")
    private String description;
}
