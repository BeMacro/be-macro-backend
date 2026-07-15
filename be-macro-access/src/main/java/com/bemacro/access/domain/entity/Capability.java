package com.bemacro.access.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class Capability {

    private UUID id;

    private String key;

    private String name;

    private String resourceType;

    private String action;

    private String description;

    private String status = "ACTIVE";
}
