package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class TeamAncestor {

    private UUID id;

    private Team team;

    private Team ancestor;

    private Integer depth;

    private Instant createdAt;
}
