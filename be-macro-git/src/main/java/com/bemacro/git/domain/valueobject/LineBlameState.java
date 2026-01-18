package com.bemacro.git.domain.valueobject;

import java.time.Instant;

/**
 * LineBlameState represents the blame state of a single line at a specific point in time.
 * Contains information about who wrote the line, when, and what the line content is.
 *
 * @param content the actual line content
 * @param authorEmail the email of the contributor who wrote this line
 * @param commitSha the commit SHA where this line was introduced/modified
 * @param commitDate the commit date when this line was introduced/modified
 *
 * @author Ömer Karabaş
 */
public record LineBlameState(
        String content,
        String authorEmail,
        String commitSha,
        Instant commitDate
) {
    /**
     * Compact constructor with validation.
     */
    public LineBlameState {
        if (content == null) {
            content = "";
        }
        if (authorEmail == null || authorEmail.isBlank()) {
            throw new IllegalArgumentException("Author email cannot be null or blank");
        }
        if (commitSha == null || commitSha.isBlank()) {
            throw new IllegalArgumentException("Commit SHA cannot be null or blank");
        }
        if (commitDate == null) {
            throw new IllegalArgumentException("Commit date cannot be null");
        }
    }
}
