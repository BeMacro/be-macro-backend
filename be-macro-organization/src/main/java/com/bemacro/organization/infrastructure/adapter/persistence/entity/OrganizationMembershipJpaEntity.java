package com.bemacro.organization.infrastructure.adapter.persistence.entity;

import com.bemacro.domain.entity.BaseEntity;
import com.bemacro.organization.domain.enums.MembershipStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "organization_memberships",
       uniqueConstraints = @UniqueConstraint(columnNames = {"org_id", "user_id", "status"}))
@Getter
@Setter
public class OrganizationMembershipJpaEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "org_id", nullable = false)
    private OrganizationJpaEntity organization;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserJpaEntity user;

    @Column(name = "role_code", nullable = false)
    private String roleCode;

    @Column(name = "workforce_type")
    private String workforceType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private MembershipStatus status = MembershipStatus.ACTIVE;

    @Column(name = "title")
    private String title;

    @Column(name = "source")
    private String source;

    @ElementCollection
    @CollectionTable(name = "organization_membership_external_ids",
                     joinColumns = @JoinColumn(name = "membership_id"))
    @Column(name = "external_id")
    private Set<String> externalIds = new HashSet<>();

    @Column(name = "joined_at")
    private Instant joinedAt;
}
