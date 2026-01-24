package com.bemacro.git.application.service.metrics.dto;

import lombok.Builder;

import java.time.LocalDate;

/**
 * Request DTO for metric drill-down queries.
 *
 * @author Ömer Karabaş
 */
@Builder
public record DrillDownRequest(
        MetricType metricType,
        LocalDate startDate,
        LocalDate endDate,
        String authorEmail,
        String workTypeFilter,
        String sizeFilter,
        String statusFilter,
        int page,
        int size,
        String sortBy,
        String sortDir
) {
    public enum MetricType {
        TIME_TO_MERGE,
        TIME_TO_FIRST_REVIEW,
        REVIEW_ROUNDS,
        PR_SIZE,
        REWORK_RATE,
        WORK_TYPE,
        COMMITS,
        CONTRIBUTORS
    }

    /**
     * Default values for pagination.
     */
    public static DrillDownRequest withDefaults(MetricType type, LocalDate start, LocalDate end) {
        return DrillDownRequest.builder()
                .metricType(type)
                .startDate(start)
                .endDate(end)
                .page(0)
                .size(20)
                .sortBy("created_at")
                .sortDir("DESC")
                .build();
    }
}
