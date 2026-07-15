package com.bemacro.access.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class RoleAssignment {

    private UUID id;

    private UUID roleId;

    private String principalType;

    private UUID principalId;

    private String scopeType;

    private UUID scopeId;

    private UUID grantedBy;

    private Instant grantedAt;
}
