package com.bemacro.organization.domain.entity;

import com.bemacro.organization.domain.enums.MembershipStatus;
import com.bemacro.organization.domain.enums.MembershipType;
import com.bemacro.organization.domain.enums.TeamRole;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class TeamMembership {

    private UUID id;

    private Team team;

    private User user;

    private TeamRole role = TeamRole.MEMBER;

    private Boolean isPrimary = false;

    private MembershipType membershipType = MembershipType.PRIMARY;

    private MembershipStatus status = MembershipStatus.ACTIVE;
}
