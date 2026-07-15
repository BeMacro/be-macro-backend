package com.bemacro.organization.domain.entity;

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

    private String membershipType = "PRIMARY";

    private String status = "ACTIVE";
}
