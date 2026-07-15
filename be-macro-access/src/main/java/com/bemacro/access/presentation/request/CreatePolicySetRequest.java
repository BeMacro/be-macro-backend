package com.bemacro.access.presentation.request;

import java.util.UUID;

public record CreatePolicySetRequest(
    UUID organizationId,
    String name
) {}
