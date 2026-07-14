package com.bemacro.git.presentation.dto.scm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewResponse {

    private String externalId;
    private String reviewerUsername;
    private String reviewerEmail;
    private com.bemacro.git.domain.valueobject.constants.ReviewState state;
    private String body;
    private Instant submittedAt;
}
