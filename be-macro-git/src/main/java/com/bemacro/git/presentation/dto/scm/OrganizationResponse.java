package com.bemacro.git.presentation.dto.scm;

import lombok.Builder;

@Builder
public record OrganizationResponse(
        String id,
        String name,
        String avatarUrl,
        int repositoryCount) {
}
