package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain entity representing the relationship between a Pull Request and a Commit.
 * This is a junction table that maintains the chronological order of commits within a PR.
 *
 * IMPORTANT: This relationship is created once during PR sync and never recalculated.
 * We do NOT re-calculate commits from PR data - we use the pre-calculated commit data.
 *
 * @author Ömer Karabaş
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequestCommit {

    private UUID id;

    /**
     * Pull Request ID.
     */
    private UUID prId;

    /**
     * Commit SHA (references the commits table).
     */
    private String commitSha;

    /**
     * Order index of this commit in the PR (chronological order).
     * Starts from 0.
     */
    private int orderIndex;

    /**
     * When this relationship was created.
     */
    private Instant createdAt;

    /**
     * When this relationship was last updated.
     */
    private Instant updatedAt;
}
