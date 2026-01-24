package com.bemacro.git.application.service.bottleneck.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a PR affected by a bottleneck.
 */
@Data
@Builder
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
