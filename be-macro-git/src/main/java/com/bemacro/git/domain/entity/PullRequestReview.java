package com.bemacro.git.domain.entity;

import com.bemacro.integration.core.presentation.model.ReviewState;
import com.bemacro.git.domain.valueobject.Contributor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Pull Request Review domain entity.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PullRequestReview {

    private UUID id;
    private UUID pullRequestId;
    private String externalId;
    private Contributor reviewer;
    private ReviewState state;
    private String body;
    private Instant submittedAt;
}
