package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Domain entity representing file churn metrics for a period.
 * Tracks how many times a file has changed and by whom.
 *
 * @author Ömer Karabaş
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileChurnMetrics {

    private UUID id;

    /**
     * Analysis ID this metrics belong to.
     */
    private UUID analysisId;

    /**
     * File path (relative to repository root).
     */
    private String filePath;

    /**
     * Start of the analysis period.
     */
    private Instant periodStart;

    /**
     * End of the analysis period.
     */
    private Instant periodEnd;

    /**
     * Number of times this file was changed in the period.
     */
    private int changeCount;

    /**
     * List of unique author emails who changed this file.
     * Stored as JSON in database.
     */
    private List<String> uniqueAuthors;

    /**
     * Total lines changed (additions + deletions).
     */
    private Integer linesChanged;

    /**
     * Risk level based on change count (LOW, MEDIUM, HIGH).
     */
    private String riskLevel;

    /**
     * When these metrics were calculated.
     */
    private Instant createdAt;
}
