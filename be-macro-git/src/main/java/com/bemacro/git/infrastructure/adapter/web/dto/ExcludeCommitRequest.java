package com.bemacro.git.infrastructure.adapter.web.dto;

/**
 * Request DTO for excluding a commit.
 */
public record ExcludeCommitRequest(
        String commitSha,
        String reason
) {}
