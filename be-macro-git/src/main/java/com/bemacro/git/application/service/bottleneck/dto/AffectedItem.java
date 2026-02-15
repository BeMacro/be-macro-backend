package com.bemacro.git.application.service.bottleneck.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/**
 * Represents an affected PR or commit in a bottleneck.
 * Contains essential info for UI display and navigation.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AffectedItem {
    /** Unique identifier (PR number or commit SHA). */
    private String id;
    /** Display title (PR title or commit message). */
    private String title;
    /** URL to view the item in the external system. */
    private String url;
    /** Author name. */
    private String author;
    /** Creation or commit date. */
    private Instant date;
    /** Current state (e.g., open, merged, closed). */
    private String state;
}
