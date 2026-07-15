package com.bemacro.organization.domain.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class Invite {

    private UUID id;

    private Organization organization;

    private String email;

    private String roleCode;

    private String token;

    private String status = "PENDING";

    private UUID invitedBy;

    private Instant createdAt;

    private Instant expiresAt;

    private Instant acceptedAt;
}