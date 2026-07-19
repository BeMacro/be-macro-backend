package com.bemacro.organization.domain.entity;

import com.bemacro.organization.domain.enums.OrganizationStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class Organization {

    private UUID id;

    private String name;

    private String slug;

    private String type;

    private OrganizationStatus status = OrganizationStatus.ACTIVE;

    private String description;

    private UUID createdBy;

    private Instant archivedAt;

    private List<OrganizationLevel> levels = new ArrayList<>();
}
