package com.bemacro.git.presentation.request;

/**
 * Request DTO for excluding a commit.
 */
public record ExcludeCommitRequest(
        String commitSha,
        String reason
) {}
