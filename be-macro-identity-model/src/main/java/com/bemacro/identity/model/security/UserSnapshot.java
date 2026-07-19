package com.bemacro.identity.model.security;

import java.time.Instant;
import java.util.UUID;

public record UserSnapshot(
    UUID id,
    String email,
    String fullName,
    String keycloakSubject,
    String provisioningStatus,
    String source,
    String status,
    Instant lastLoginAt
) {}