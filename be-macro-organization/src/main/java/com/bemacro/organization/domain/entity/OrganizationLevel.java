package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class OrganizationLevel {

    private UUID id;

    private Organization organization;

    private String name;

    private Integer levelIndex;

    private String description;

    private Integer maxDepth;

    private Boolean allowsSubTeams;

    private String defaultRoleName;
}
