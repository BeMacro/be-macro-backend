package com.bemacro.git.application.dto;

import lombok.Builder;

/**
 * Display info for a single source (org or user) on analysis cards.
 * When personal is true, frontend should not show user avatar (use platform icon).
 */
@Builder
public record SourceDisplayDto(
        String name,
        String avatarUrl,
        boolean personal) {
}