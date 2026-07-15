package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
public class Team {

    private UUID id;

    private Organization organization;

    private String name;

    private String slug;

    private OrganizationLevel level;

    private Team parentTeam;

    private Set<Team> childTeams = new HashSet<>();

    private Integer depthLevel;

    private Boolean isExternal = false;

    private String vendorName;

    private String externalReferenceId;

    private String status = "ACTIVE";

    private Instant archivedAt;

    private String source;
}
