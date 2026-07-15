package com.bemacro.access.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class AuthorizationRule {

    private UUID id;

    private UUID policySetId;

    private String name;

    private UUID capabilityId;

    private String effect;

    private int priority;

    private String conditionTree;

    private String status = "DRAFT";

    private int version = 1;

    private UUID createdBy;

    private UUID publishedBy;

    private Instant publishedAt;
}
