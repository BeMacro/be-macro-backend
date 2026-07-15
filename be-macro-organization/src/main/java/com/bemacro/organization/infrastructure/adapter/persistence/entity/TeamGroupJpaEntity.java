package com.bemacro.organization.infrastructure.adapter.persistence.entity;

import com.bemacro.domain.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "team_groups",
       uniqueConstraints = @UniqueConstraint(columnNames = {"org_id", "slug"}))
@Getter
@Setter
public class TeamGroupJpaEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "org_id", nullable = false)
    private OrganizationJpaEntity organization;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "slug")
    private String slug;

    @Column(name = "kind", nullable = false)
    private String kind = "CUSTOM";

    @Column(name = "description", length = 1000)
    private String description;
}
