package com.bemacro.organization.presentation.dto;

import com.bemacro.organization.domain.enums.AuditOutcome;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
    UUID id,
    UUID actorId,
    String actorEmail,
    String actorDisplayName,
    String action,
    String targetType,
    UUID targetId,
    String reason,
    AuditOutcome outcome,
    String errorMessage,
    Instant createdAt
) {}
