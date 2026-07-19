package com.bemacro.organization.domain.entity;

import com.bemacro.organization.domain.enums.AuditOutcome;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class AuditLog {

    private UUID id;

    private UUID actorId;

    private String actorEmail;

    private String actorDisplayName;

    private String action;

    private String targetType;

    private UUID targetId;

    private String reason;

    private AuditOutcome outcome;

    private String errorMessage;

    private UUID organizationId;

    private Instant createdAt;
}
