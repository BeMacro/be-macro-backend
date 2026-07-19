package com.bemacro.access.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class AuthorizationDecision {

    private final boolean isAllowed;

    private final String matchedRuleName;

    private final String matchedRoleName;

    private final String matchedScope;

    private final UUID inheritedFromTeamId;

    private final String reason;
}
