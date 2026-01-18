package com.bemacro.integration.github.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Pull Request Review data transfer object.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PRReviewDTO {

    private Long externalId;
    private String reviewerLogin;
    private String reviewerEmail;
    private ReviewState state;
    private String body;
    private Instant submittedAt;
    private String commitId;
}
