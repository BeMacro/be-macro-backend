package com.bemacro.organization.domain.entity;

import com.bemacro.domain.entity.BaseEntity;
import com.bemacro.organization.domain.enums.TeamRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "team_memberships",
       uniqueConstraints = @UniqueConstraint(
           columnNames = {"team_id", "user_id"}))
@Getter
@Setter
public class TeamMembership extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private TeamRole role = TeamRole.MEMBER;

    @Column(name = "is_primary")
    private Boolean isPrimary = false;
}
