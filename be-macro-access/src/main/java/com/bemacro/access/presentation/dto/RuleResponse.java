package com.bemacro.access.presentation.dto;

import java.util.UUID;

public record RuleResponse(
    UUID id,
    UUID policySetId,
    String name,
    UUID capabilityId,
    String effect,
    int priority,
    String conditionTree,
    String status,
    int version
) {}
