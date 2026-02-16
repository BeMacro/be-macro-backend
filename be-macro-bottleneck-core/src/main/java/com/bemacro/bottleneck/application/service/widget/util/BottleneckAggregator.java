package com.bemacro.bottleneck.application.service.widget.util;

import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Utility class for aggregating bottleneck results by ruleCode.
 * Eliminates duplicate aggregation logic across widget providers.
 */
public final class BottleneckAggregator {

    private BottleneckAggregator() {
        // Utility class
    }

    /**
     * Aggregated bottleneck result.
     * Combines multiple detections of the same rule into one entry.
     */
    @Data
    @Builder
    public static class AggregatedBottleneck {
        private String ruleCode;
        private String severity;
        private String rootCauseMessage;
        private String subjectType;
        private int affectedCount;
        private Instant detectedAt;
    }

    /**
     * Entry for bottleneck lists with title.
     */
    @Data
    @Builder
    public static class BottleneckEntry {
        private String typeCode;
        private String title;
        private int affectedCount;
    }

    /**
     * Aggregate results by ruleCode, summing affectedCount.
     *
     * @param results The bottleneck results to aggregate
     * @return Map of ruleCode to AggregatedBottleneck
     */
    public static Map<String, AggregatedBottleneck> aggregateByRuleCode(List<BottleneckResultDto> results) {
        Map<String, AggregatedBottleneck> aggregated = new LinkedHashMap<>();

        for (BottleneckResultDto r : results) {
            String key = r.getRuleCode();
            if (aggregated.containsKey(key)) {
                // Merge: add affected count
                AggregatedBottleneck existing = aggregated.get(key);
                aggregated.put(key, AggregatedBottleneck.builder()
                    .ruleCode(existing.getRuleCode())
                    .severity(existing.getSeverity())
                    .rootCauseMessage(existing.getRootCauseMessage())
                    .subjectType(existing.getSubjectType())
                    .affectedCount(existing.getAffectedCount() + r.getAffectedCount())
                    .detectedAt(existing.getDetectedAt())
                    .build());
            } else {
                // New entry
                aggregated.put(key, AggregatedBottleneck.builder()
                    .ruleCode(r.getRuleCode())
                    .severity(r.getSeverity())
                    .rootCauseMessage(r.getRootCauseMessage())
                    .subjectType(r.getSubjectType())
                    .affectedCount(r.getAffectedCount())
                    .detectedAt(r.getDetectedAt())
                    .build());
            }
        }

        return aggregated;
    }

    /**
     * Aggregate results into BottleneckEntry list with titles.
     *
     * @param results The bottleneck results to aggregate
     * @param titleResolver Function to resolve title from ruleCode
     * @return List of deduplicated BottleneckEntry
     */
    public static List<BottleneckEntry> aggregateToEntries(
            List<BottleneckResultDto> results,
            Function<String, String> titleResolver) {

        Map<String, BottleneckEntry> deduplicated = new LinkedHashMap<>();

        for (BottleneckResultDto r : results) {
            String key = r.getRuleCode();
            if (deduplicated.containsKey(key)) {
                // Merge: add affected count
                BottleneckEntry existing = deduplicated.get(key);
                deduplicated.put(key, BottleneckEntry.builder()
                    .typeCode(existing.getTypeCode())
                    .title(existing.getTitle())
                    .affectedCount(existing.getAffectedCount() + r.getAffectedCount())
                    .build());
            } else {
                // New entry
                deduplicated.put(key, BottleneckEntry.builder()
                    .typeCode(r.getRuleCode())
                    .title(titleResolver.apply(r.getRuleCode()))
                    .affectedCount(r.getAffectedCount())
                    .build());
            }
        }

        return deduplicated.values().stream()
            .sorted((a, b) -> a.getTitle().compareToIgnoreCase(b.getTitle()))
            .collect(Collectors.toList());
    }

    /**
     * Get severity order for sorting (CRITICAL first, then WARNING, then INFO).
     */
    public static int severityOrder(String severity) {
        if (severity == null) return 99;
        return switch (severity) {
            case "CRITICAL" -> 0;
            case "WARNING" -> 1;
            case "INFO" -> 2;
            default -> 99;
        };
    }
}
