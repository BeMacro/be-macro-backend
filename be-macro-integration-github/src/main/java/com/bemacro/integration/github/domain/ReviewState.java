package com.bemacro.integration.github.domain;

/**
 * Review state for pull request reviews.
 */
public enum ReviewState {
    APPROVED,
    CHANGES_REQUESTED,
    COMMENTED,
    DISMISSED,
    PENDING
}
