package com.bemacro.access.presentation.request;

import java.util.UUID;

public record CreateRuleRequest(
    UUID policySetId,
    String name,
    UUID capabilityId,
    String effect,
    int priority,
    String conditionTree,
    UUID createdBy
) {}
