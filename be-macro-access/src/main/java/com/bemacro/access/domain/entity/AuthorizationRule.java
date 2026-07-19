package com.bemacro.access.domain.entity;

import com.bemacro.access.domain.enums.RuleEffect;
import com.bemacro.common.enums.EntityStatus;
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

    private RuleEffect effect;

    private int priority;

    private String conditionTree;

    private EntityStatus status = EntityStatus.DRAFT;

    private int version = 1;

    private UUID createdBy;

    private UUID publishedBy;

    private Instant publishedAt;
}
