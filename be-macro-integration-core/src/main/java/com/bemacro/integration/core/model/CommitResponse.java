package com.bemacro.integration.core.model;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

/**
 * Response model for commit data from SCM platforms.
 */
@Builder
public record CommitResponse(
        String sha,
        String message,
        String authorName,
        String authorEmail,
        String authorUsername,
        String committerName,
        String committerEmail,
        Instant authorDate,
        Instant committerDate,
        List<String> parentShas,
        String webUrl,
        Integer additions,
        Integer deletions,
        Integer filesChanged
) {
    public static CommitResponse empty() {
        return CommitResponse.builder()
                .sha("")
                .message("")
                .authorName("")
                .authorEmail("")
                .committerName("")
                .committerEmail("")
                .parentShas(List.of())
                .additions(0)
                .deletions(0)
                .filesChanged(0)
                .build();
    }
}
