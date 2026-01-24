package com.bemacro.git.application.service.bottleneck.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/**
 * Represents a commit affected by a bottleneck (e.g., large commit).
 */
@Data
@Builder
public class AffectedCommitItem {
    private String sha;
    private String message;
    private String author;
    private Integer linesChanged;
    private Integer additions;
    private Integer deletions;
    private Instant authorDate;
}
