package com.bemacro.organization.infrastructure.adapter.persistence.entity;

import com.bemacro.domain.entity.BaseEntity;
import com.bemacro.organization.domain.enums.TeamStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "teams")
@Getter
@Setter
public class TeamJpaEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "org_id", nullable = false)
    private OrganizationJpaEntity organization;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "slug")
    private String slug;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "level_id", nullable = false)
    private OrganizationLevelJpaEntity level;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_team_id")
    private TeamJpaEntity parentTeam;

    @OneToMany(mappedBy = "parentTeam")
    private Set<TeamJpaEntity> childTeams = new HashSet<>();

    @Column(name = "depth_level")
    private Integer depthLevel;

    @Column(name = "is_external")
    private Boolean isExternal = false;

    @Column(name = "vendor_name")
    private String vendorName;

    @Column(name = "external_reference_id")
    private String externalReferenceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TeamStatus status = TeamStatus.ACTIVE;

    @Column(name = "archived_at")
    private Instant archivedAt;

    @Column(name = "source")
    private String source;
}
