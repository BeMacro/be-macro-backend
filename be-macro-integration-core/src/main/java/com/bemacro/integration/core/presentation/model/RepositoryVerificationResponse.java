package com.bemacro.integration.core.presentation.model;

import lombok.Builder;

/**
 * Response for repository URL verification.
 * Used to check if a token has access to a specific repository.
 */
@Builder
public record RepositoryVerificationResponse(
        boolean accessible,
        String platform,
        String organization,
        String repositoryName,
        String repositoryFullName,
        String defaultBranch,
        String visibility,
        String error) {

    public static RepositoryVerificationResponse success(
            String platform,
            String organization,
            String repositoryName,
            String repositoryFullName,
            String defaultBranch,
            boolean isPrivate) {
        return RepositoryVerificationResponse.builder()
                .accessible(true)
                .platform(platform)
                .organization(organization)
                .repositoryName(repositoryName)
                .repositoryFullName(repositoryFullName)
                .defaultBranch(defaultBranch)
                .visibility(isPrivate ? "private" : "public")
                .build();
    }

    public static RepositoryVerificationResponse failure(String error) {
        return RepositoryVerificationResponse.builder()
                .accessible(false)
                .error(error)
                .build();
    }
}
