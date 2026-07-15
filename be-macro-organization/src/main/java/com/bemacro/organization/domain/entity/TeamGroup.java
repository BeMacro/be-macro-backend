package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class TeamGroup {

    private UUID id;

    private Organization organization;

    private String name;

    private String slug;

    private String kind = "CUSTOM";

    private String description;
}
