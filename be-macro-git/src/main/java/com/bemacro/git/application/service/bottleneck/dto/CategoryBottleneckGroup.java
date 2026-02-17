package com.bemacro.git.application.service.bottleneck.dto;

import com.bemacro.bottleneck.domain.valueobject.Severity;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Groups bottlenecks by category for UI display.
 * Each group contains bottlenecks of the same category with summary info.
 */
@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CategoryBottleneckGroup {

    /** Category enum value. */
    private BottleneckCategory category;

    /** Category code for frontend routing. */
    private String categoryCode;

    /** Human-readable category name. */
    private String categoryName;

    /** Category description. */
    private String categoryDescription;

    /** Highest severity in this category (for badge display). */
    private Severity highestSeverity;

    /** Total number of bottlenecks in this category. */
    private int bottleneckCount;

    /** Total number of affected items across all bottlenecks. */
    private int totalAffectedCount;

    /** Number of critical bottlenecks. */
    private int criticalCount;

    /** Number of warning bottlenecks. */
    private int warningCount;

    /** Number of info bottlenecks. */
    private int infoCount;

    /** List of bottlenecks in this category. */
    private List<BottleneckItem> bottlenecks;

    /**
     * Creates a group from a list of bottlenecks.
     */
    public static CategoryBottleneckGroup fromBottlenecks(
            BottleneckCategory category,
            List<BottleneckItem> bottlenecks) {

        int criticalCount = 0;
        int warningCount = 0;
        int infoCount = 0;
        int totalAffected = 0;
        Severity highest = Severity.INFO;

        for (BottleneckItem item : bottlenecks) {
            if (item.getAffectedCount() != null) {
                totalAffected += item.getAffectedCount();
            }
            switch (item.getSeverity()) {
                case CRITICAL -> {
                    criticalCount++;
                    highest = Severity.CRITICAL;
                }
                case WARNING -> {
                    warningCount++;
                    if (highest != Severity.CRITICAL) {
                        highest = Severity.WARNING;
                    }
                }
                case INFO -> infoCount++;
            }
        }

        return CategoryBottleneckGroup.builder()
                .category(category)
                .categoryCode(category.getCode())
                .categoryName(category.getDisplayName())
                .categoryDescription(category.getDescription())
                .highestSeverity(highest)
                .bottleneckCount(bottlenecks.size())
                .totalAffectedCount(totalAffected)
                .criticalCount(criticalCount)
                .warningCount(warningCount)
                .infoCount(infoCount)
                .bottlenecks(bottlenecks)
                .build();
    }

    /**
     * Creates an empty group (all OK status).
     */
    public static CategoryBottleneckGroup empty(BottleneckCategory category) {
        return CategoryBottleneckGroup.builder()
                .category(category)
                .categoryCode(category.getCode())
                .categoryName(category.getDisplayName())
                .categoryDescription(category.getDescription())
                .highestSeverity(null)
                .bottleneckCount(0)
                .totalAffectedCount(0)
                .criticalCount(0)
                .warningCount(0)
                .infoCount(0)
                .bottlenecks(List.of())
                .build();
    }

    /**
     * Check if this category has any bottlenecks.
     */
    public boolean hasBottlenecks() {
        return bottleneckCount > 0;
    }

    /**
     * Check if this category is healthy (no critical/warning).
     */
    public boolean isHealthy() {
        return criticalCount == 0 && warningCount == 0;
    }
}
