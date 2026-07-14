package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class TeamMetricProvider {

    private UUID id;

    private Team team;

    private String name;

    private Boolean enabled = true;

    private List<TeamMetricSource> sources = new ArrayList<>();
}
