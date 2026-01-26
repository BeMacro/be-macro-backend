package com.bemacro.git.infrastructure.adapter.web.dto;

import com.bemacro.git.domain.entity.ExcludedCommit;

import java.time.Instant;

/**
 * Response DTO for excluded commit.
 */
public record ExcludedCommitDto(
        Long id,
        String commitSha,
        Instant excludedAt,
        String excludedBy,
        String reason
) {
    public static ExcludedCommitDto from(ExcludedCommit entity) {
        return new ExcludedCommitDto(
                entity.getId(),
                entity.getCommitSha(),
                entity.getExcludedAt(),
                entity.getExcludedBy(),
                entity.getReason()
        );
    }
}
