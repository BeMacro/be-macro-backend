package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class MembershipAuditLog {

    private UUID id;

    private UUID orgId;

    private UUID userId;

    private String event;

    private UUID actorId;

    private Instant occurredAt;

    private String beforeState;

    private String afterState;

    private String correlationId;
}
