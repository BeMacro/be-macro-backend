package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExcludedCommit {

    private Long id;

    private UUID analysisId;

    private String commitSha;

    @Builder.Default
    private Instant excludedAt = Instant.now();

    private String excludedBy;

    private String reason;
}
