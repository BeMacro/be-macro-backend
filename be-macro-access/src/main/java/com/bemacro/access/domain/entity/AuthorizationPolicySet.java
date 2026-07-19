package com.bemacro.access.domain.entity;

import com.bemacro.common.enums.EntityStatus;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class AuthorizationPolicySet {

    private UUID id;

    private UUID organizationId;

    private String name;

    private String combiningAlgorithm = "DENY_OVERRIDES";

    private EntityStatus status = EntityStatus.ACTIVE;

    private List<AuthorizationRule> rules;
}
