package com.bemacro.organization.domain.entity;

import com.bemacro.organization.domain.enums.MembershipStatus;
import com.bemacro.organization.domain.enums.WorkforceType;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
public class OrganizationMembership {

    private UUID id;

    private Organization organization;

    private User user;

    private String roleCode;

    private WorkforceType workforceType;

    private MembershipStatus status = MembershipStatus.ACTIVE;

    private String title;

    private String source;

    private String externalId;

    private Instant joinedAt;
}
