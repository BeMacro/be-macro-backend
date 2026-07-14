package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class Organization {

    private UUID id;

    private String name;

    private List<OrganizationLevel> levels = new ArrayList<>();
}
