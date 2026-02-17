package com.bemacro.integration.core.presentation.model;

import lombok.Builder;

/**
 * Organization/Workspace response from SCM providers.
 */
@Builder
public record OrganizationResponse(
        String id,
        String name,
        String avatarUrl,
        int repositoryCount) {
}
