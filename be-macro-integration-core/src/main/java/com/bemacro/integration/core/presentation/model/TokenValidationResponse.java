package com.bemacro.integration.core.presentation.model;

import lombok.Builder;

/**
 * Token validation response.
 */
@Builder
public record TokenValidationResponse(
        boolean valid,
        String username,
        String displayName,
        String email,
        String avatarUrl,
        String errorMessage) {
    public static TokenValidationResponse success(String username, String displayName, String email, String avatarUrl) {
        return TokenValidationResponse.builder()
                .valid(true)
                .username(username)
                .displayName(displayName)
                .email(email)
                .avatarUrl(avatarUrl)
                .build();
    }

    public static TokenValidationResponse failure(String errorMessage) {
        return TokenValidationResponse.builder()
                .valid(false)
                .errorMessage(errorMessage)
                .build();
    }
}
