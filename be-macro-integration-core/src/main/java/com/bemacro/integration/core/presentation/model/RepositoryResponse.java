package com.bemacro.integration.core.presentation.model;

import lombok.Builder;

/**
 * Repository response from SCM providers.
 */
@Builder
public record RepositoryResponse(
        String id,
        String name,
        String fullName,
        String description,
        boolean isPrivate,
        String defaultBranch,
        String cloneUrl) {
}
