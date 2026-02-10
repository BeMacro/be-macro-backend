package com.bemacro.git.application.service.bottleneck.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a PR affected by a bottleneck.
 * No-args constructor required for Jackson deserialization (e.g. from bottleneck_detection_results payload).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AffectedPrItem {
    private UUID id;
    private Integer number;
    private String title;
    private String author;
    private Double value;
    private String unit;
    private Instant createdAt;
    private String url;
}
