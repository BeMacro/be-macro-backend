package com.bemacro.git.application.service.bottleneck.dto;

import lombok.Data;

import java.time.Instant;

/**
 * PR item for bottleneck summary/drill-down (id, number, title, author, dates, state).
 */
@Data
public class PrMetricItemDto {
    private String prId;
    private Integer prNumber;
    private String title;
    private String author;
    private Instant createdAt;
    private Instant mergedAt;
    private String state;
}
