package com.bemacro.specification.infrastructure.adapter.bottleneck;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.BottleneckTypeDefinitionDto;
import com.bemacro.bottleneck.application.port.output.BottleneckWidgetDataPort;
import com.bemacro.bottleneck.domain.definition.AtomicRuleDefinition;
import com.bemacro.bottleneck.domain.valueobject.Operator;
import com.bemacro.specification.application.port.output.SpecificationBottleneckDetectionResultRepository;
import com.bemacro.specification.application.service.bottleneck.SpecificationBottleneckDetectionService;
import com.bemacro.specification.application.service.bottleneck.SpecificationBottleneckDetectionService.BottleneckItem;
import com.bemacro.specification.application.service.bottleneck.SpecificationBottleneckDetectionService.BottleneckSummary;
import com.bemacro.specification.application.service.bottleneck.SpecificationBottleneckDetectionService.SpecificationBottleneckResponse;
import com.bemacro.specification.application.service.bottleneck.dto.SpecificationBottleneckType;
import com.bemacro.specification.domain.entity.SpecificationBottleneckDetectionResult;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Specification module's implementation of BottleneckWidgetDataPort.
 * Provides bottleneck data to the reusable widget providers.
 * 
 * Historical data support:
 * - Results are persisted in specification_bottleneck_detection_results table
 * - Enables trend analysis and previous period comparison
 *
 * @author Ömer Karabas
 */
@Component
@RequiredArgsConstructor
public class SpecificationBottleneckWidgetDataAdapter implements BottleneckWidgetDataPort {

    private final SpecificationBottleneckDetectionService detectionService;
    private final SpecificationBottleneckDefinitionProvider definitionProvider;
    private final SpecificationItemRepository itemRepository;
    private final SpecificationBottleneckDetectionResultRepository resultRepository;

    @Override
    public String getContextType() {
        return "SPECIFICATION";
    }

    @Override
    public List<BottleneckResultDto> getResults(UUID contextId, LocalDate startDate, LocalDate endDate) {
        Instant start = startDate.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant end = endDate.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);

        // Get persisted results from DB
        List<SpecificationBottleneckDetectionResult> results = 
            resultRepository.findByAnalysisIdAndDateRange(contextId, start, end);

        // If no persisted results, fall back to on-the-fly detection
        if (results.isEmpty()) {
            return getResultsFromDetection(contextId);
        }

        return results.stream()
            .map(this::toDto)
            .collect(Collectors.toList());
    }

    @Override
    public List<BottleneckResultDto> getPreviousPeriodResults(UUID contextId, LocalDate startDate, LocalDate endDate) {
        // Calculate previous period with same duration (same as Git implementation)
        long days = ChronoUnit.DAYS.between(startDate, endDate);
        LocalDate prevEnd = startDate.minusDays(1);
        LocalDate prevStart = prevEnd.minusDays(days);

        return getResults(contextId, prevStart, prevEnd);
    }

    /**
     * Fallback method: Detect bottlenecks on-the-fly when no persisted results exist.
     */
    private List<BottleneckResultDto> getResultsFromDetection(UUID contextId) {
        SpecificationBottleneckResponse response = detectionService.detectBottlenecks(contextId);
        List<BottleneckResultDto> results = new ArrayList<>();

        for (BottleneckItem item : response.itemBottlenecks()) {
            results.add(toDto(item, contextId));
        }
        for (BottleneckSummary summary : response.analysisSummaries()) {
            results.add(toDto(summary, contextId));
        }

        return results;
    }

    /**
     * Convert persisted result entity to DTO.
     */
    private BottleneckResultDto toDto(SpecificationBottleneckDetectionResult result) {
        return BottleneckResultDto.builder()
            .contextId(result.getAnalysisId())
            .ruleCode(result.getRuleCode())
            .severity(result.getSeverity())
            .rootCauseMessage(result.getRootCauseMessage())
            .subjectType(result.getSubjectType())
            .subjectId(result.getSubjectId())
            .affectedCount(result.getAffectedCount())
            .payload(result.getPayload())
            .detectedAt(result.getDetectedAt())
            .build();
    }

    @Override
    public int getTotalBottleneckTypes() {
        return SpecificationBottleneckType.values().length;
    }

    @Override
    public List<BottleneckTypeDefinitionDto> getTypeDefinitions() {
        return definitionProvider.getDefinitions(Locale.getDefault());
    }

    @Override
    public Optional<AtomicRuleDefinition> getRuleDefinition(String ruleCode) {
        try {
            SpecificationBottleneckType type = SpecificationBottleneckType.valueOf(ruleCode);
            return Optional.of(buildRuleDefinition(type));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID contextId, String typeCode, LocalDate startDate, LocalDate endDate) {
        SpecificationBottleneckResponse response = detectionService.detectBottlenecks(contextId);

        // Filter items by type
        SpecificationBottleneckType targetType;
        try {
            targetType = SpecificationBottleneckType.valueOf(typeCode);
        } catch (IllegalArgumentException e) {
            return Collections.emptyList();
        }

        return response.itemBottlenecks().stream()
            .filter(item -> item.bottleneckType() == targetType)
            .map(this::toAffectedItem)
            .collect(Collectors.toList());
    }

    private BottleneckResultDto toDto(BottleneckItem item, UUID contextId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (item.value() != null) {
            payload.put("actualValue", item.value());
            payload.put("unit", item.unit());
        }
        payload.put("itemKey", item.itemKey());
        payload.put("itemType", item.itemType());
        payload.put("itemState", item.itemState());
        payload.put("itemPhase", item.itemPhase());

        return BottleneckResultDto.builder()
            .contextId(contextId)
            .ruleCode(item.bottleneckType().name())
            .severity(determineSeverity(item))
            .rootCauseMessage(item.description())
            .subjectType("SPEC_ITEM")
            .subjectId(item.itemId().toString())
            .affectedCount(1)
            .payload(payload)
            .detectedAt(Instant.now())
            .build();
    }

    private BottleneckResultDto toDto(BottleneckSummary summary, UUID contextId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (summary.value() != null) {
            payload.put("actualValue", summary.value().doubleValue());
            payload.put("unit", summary.unit());
        }

        return BottleneckResultDto.builder()
            .contextId(contextId)
            .ruleCode(summary.type().name())
            .severity(determineSeverity(summary))
            .rootCauseMessage(summary.description())
            .subjectType("ANALYSIS")
            .subjectId(contextId.toString())
            .affectedCount(summary.value() != null ? summary.value().intValue() : 0)
            .payload(payload)
            .detectedAt(Instant.now())
            .build();
    }

    private String determineSeverity(BottleneckItem item) {
        // Determine severity based on bottleneck type and value
        return switch (item.bottleneckType()) {
            case ZOMBIE_ITEM -> item.value() != null && item.value() > 30 ? "CRITICAL" : "WARNING";
            case STALE_ITEM -> item.value() != null && item.value() > 14 ? "WARNING" : "INFO";
            case PING_PONG_ITEM -> item.value() != null && item.value() > 5 ? "CRITICAL" : "WARNING";
            case LONG_CYCLE_TIME -> item.value() != null && item.value() > 14 ? "CRITICAL" : "WARNING";
            case UNASSIGNED_ITEM -> "WARNING";
            default -> "INFO";
        };
    }

    private String determineSeverity(BottleneckSummary summary) {
        return switch (summary.type()) {
            case HIGH_WIP -> summary.value() != null && summary.value() > 20 ? "CRITICAL" : "WARNING";
            case HIGH_DEFECT_RATE -> summary.value() != null && summary.value() > 30 ? "CRITICAL" : "WARNING";
            case BLOCKED_RATIO -> summary.value() != null && summary.value() > 20 ? "CRITICAL" : "WARNING";
            default -> "INFO";
        };
    }

    private AtomicRuleDefinition buildRuleDefinition(SpecificationBottleneckType type) {
        return switch (type) {
            case ZOMBIE_ITEM -> AtomicRuleDefinition.builder()
                .code(type.name())
                .name("Zombie Item (Days in Same State)")
                .metricType("daysInState")
                .defaultOperator(Operator.GREATER_THAN)
                .defaultValue(14.0)
                .build();
            case STALE_ITEM -> AtomicRuleDefinition.builder()
                .code(type.name())
                .name("Stale Item (Days Since Update)")
                .metricType("daysSinceUpdate")
                .defaultOperator(Operator.GREATER_THAN)
                .defaultValue(7.0)
                .build();
            case PING_PONG_ITEM -> AtomicRuleDefinition.builder()
                .code(type.name())
                .name("Ping-Pong Item (Regression Count)")
                .metricType("regressionCount")
                .defaultOperator(Operator.GREATER_THAN_OR_EQUAL)
                .defaultValue(3.0)
                .build();
            case LONG_CYCLE_TIME -> AtomicRuleDefinition.builder()
                .code(type.name())
                .name("Long Cycle Time (Days)")
                .metricType("cycleTimeDays")
                .defaultOperator(Operator.GREATER_THAN)
                .defaultValue(7.0)
                .build();
            case HIGH_WIP -> AtomicRuleDefinition.builder()
                .code(type.name())
                .name("High WIP (Items In Progress)")
                .metricType("inProgressCount")
                .defaultOperator(Operator.GREATER_THAN)
                .defaultValue(10.0)
                .build();
            case BLOCKED_RATIO -> AtomicRuleDefinition.builder()
                .code(type.name())
                .name("Blocked Ratio (%)")
                .metricType("blockedPercentage")
                .defaultOperator(Operator.GREATER_THAN)
                .defaultValue(15.0)
                .build();
            case HIGH_DEFECT_RATE -> AtomicRuleDefinition.builder()
                .code(type.name())
                .name("Defect Rate (%)")
                .metricType("defectPercentage")
                .defaultOperator(Operator.GREATER_THAN)
                .defaultValue(20.0)
                .build();
            case UNASSIGNED_ITEM -> AtomicRuleDefinition.builder()
                .code(type.name())
                .name("Unassigned Item")
                .metricType("hasAssignee")
                .defaultOperator(Operator.EQUAL)
                .defaultValue(0.0)
                .build();
        };
    }

    private AffectedItemDto toAffectedItem(BottleneckItem item) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("type", item.itemType());
        metadata.put("state", item.itemState());
        metadata.put("phase", item.itemPhase());
        if (item.value() != null) {
            metadata.put("value", item.value());
            metadata.put("unit", item.unit());
        }

        return AffectedItemDto.builder()
            .id(item.itemId().toString())
            .displayName(String.format("[%s] %s", item.itemKey(), truncateTitle(item.itemTitle())))
            .subjectType("SPEC_ITEM")
            .url(item.webUrl())
            .metadata(metadata)
            .build();
    }

    private String truncateTitle(String title) {
        if (title == null) return "";
        if (title.length() > 80) {
            return title.substring(0, 77) + "...";
        }
        return title;
    }
}
