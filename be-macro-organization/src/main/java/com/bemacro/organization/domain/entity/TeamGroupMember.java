package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class TeamGroupMember {

    private UUID id;

    private TeamGroup group;

    private Team team;
}
