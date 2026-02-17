package com.bemacro.integration.core.presentation.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Unified Review response model.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewResponse {

    private String externalId;
    private String reviewerUsername;
    private String reviewerEmail;
    private ReviewState state;
    private String body;
    private Instant submittedAt;
}
