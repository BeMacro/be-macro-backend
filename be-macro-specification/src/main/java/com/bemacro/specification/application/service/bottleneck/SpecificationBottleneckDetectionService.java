package com.bemacro.specification.application.service.bottleneck;

import com.bemacro.exception.MessageResolver;
import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.specification.application.port.output.SpecificationBottleneckDetectionResultRepository;
import com.bemacro.specification.application.service.bottleneck.dto.SpecificationBottleneckType;
import com.bemacro.specification.domain.entity.PolicyConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationBottleneckDetectionResult;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.application.port.output.SpecificationAnalysisRepository;
import com.bemacro.specification.application.port.output.SpecificationItemRepository;
import lombok.Builder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Service for detecting bottlenecks in specification analysis.
 * Uses PolicyConfig thresholds to identify problematic items.
 * 
 * Supports persisting detection results for historical data and trend analysis.
 *
 * @author Ömer Karabas
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SpecificationBottleneckDetectionService {

    private final SpecificationAnalysisRepository analysisRepository;
    private final SpecificationItemRepository itemRepository;
    private final MessageResolver messageResolver;
    private final SpecificationBottleneckDetectionResultRepository resultRepository;

    /**
     * Detects all bottlenecks for the given analysis.
     *
     * @param analysisId the analysis ID
     * @return response containing all detected bottlenecks
     */
    @Transactional(readOnly = true)
    public SpecificationBottleneckResponse detectBottlenecks(UUID analysisId) {
        SpecificationAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("SpecificationAnalysis", analysisId));

        List<SpecificationItem> items = itemRepository.findByAnalysisId(analysisId);
        PolicyConfig policy = analysis.getPolicyConfig();

        if (policy == null) {
            log.warn("No policy config for analysis {}, using defaults", analysisId);
            policy = PolicyConfig.builder().build();
        }

        List<BottleneckItem> itemBottlenecks = new ArrayList<>();

        // Detect item-level bottlenecks
        itemBottlenecks.addAll(detectZombieItems(items, policy));
        itemBottlenecks.addAll(detectStaleItems(items, policy));
        itemBottlenecks.addAll(detectPingPongItems(items, policy));
        itemBottlenecks.addAll(detectLongCycleTimeItems(items, policy));
        itemBottlenecks.addAll(detectUnassignedItems(items));

        // Detect analysis-level bottlenecks
        List<BottleneckSummary> analysisSummaries = detectAnalysisBottlenecks(items, policy);

        log.info("Detected {} item bottlenecks and {} analysis bottlenecks for analysis {}",
                itemBottlenecks.size(), analysisSummaries.size(), analysisId);

        return SpecificationBottleneckResponse.builder()
                .analysisId(analysisId)
                .itemBottlenecks(itemBottlenecks)
                .analysisSummaries(analysisSummaries)
                .totalItemBottlenecks(itemBottlenecks.size())
                .build();
    }

    /**
     * Detects zombie items - stuck in same state for too long.
     */
    private List<BottleneckItem> detectZombieItems(List<SpecificationItem> items, PolicyConfig policy) {
        int thresholdDays = policy.getZombieThresholdDays() != null ? policy.getZombieThresholdDays() : 14;
        Instant threshold = Instant.now().minus(thresholdDays, ChronoUnit.DAYS);

        return items.stream()
                .filter(item -> "IN_PROGRESS".equals(item.getPhase()))
                .filter(item -> item.getUpdatedAt() != null && item.getUpdatedAt().isBefore(threshold))
                .map(item -> createBottleneckItem(
                        item,
                        SpecificationBottleneckType.ZOMBIE_ITEM,
                        calculateDaysStuck(item),
                        "days"))
                .toList();
    }

    /**
     * Detects stale items - no activity for too long.
     */
    private List<BottleneckItem> detectStaleItems(List<SpecificationItem> items, PolicyConfig policy) {
        int thresholdDays = policy.getStaleThresholdDays() != null ? policy.getStaleThresholdDays() : 7;
        Instant threshold = Instant.now().minus(thresholdDays, ChronoUnit.DAYS);

        return items.stream()
                .filter(item -> !"DONE".equals(item.getPhase()))
                .filter(item -> item.getUpdatedAt() != null && item.getUpdatedAt().isBefore(threshold))
                .map(item -> createBottleneckItem(
                        item,
                        SpecificationBottleneckType.STALE_ITEM,
                        calculateDaysSinceUpdate(item),
                        "days"))
                .toList();
    }

    /**
     * Detects ping-pong items - moved backwards too many times.
     */
    private List<BottleneckItem> detectPingPongItems(List<SpecificationItem> items, PolicyConfig policy) {
        int thresholdCount = policy.getPingPongThreshold() != null ? policy.getPingPongThreshold() : 3;

        return items.stream()
                .filter(item -> item.getRegressionCount() != null && item.getRegressionCount() >= thresholdCount)
                .map(item -> createBottleneckItem(
                        item,
                        SpecificationBottleneckType.PING_PONG_ITEM,
                        item.getRegressionCount().doubleValue(),
                        "regressions"))
                .toList();
    }

    /**
     * Detects items with long cycle time.
     */
    private List<BottleneckItem> detectLongCycleTimeItems(List<SpecificationItem> items, PolicyConfig policy) {
        int thresholdHours = policy.getLongCycleTimeHours() != null ? policy.getLongCycleTimeHours() : 168;
        double thresholdDays = thresholdHours / 24.0;

        return items.stream()
                .filter(item -> "DONE".equals(item.getPhase()))
                .filter(item -> item.getCycleTimeDays() != null && item.getCycleTimeDays() > thresholdDays)
                .map(item -> createBottleneckItem(
                        item,
                        SpecificationBottleneckType.LONG_CYCLE_TIME,
                        item.getCycleTimeDays(),
                        "days"))
                .toList();
    }

    /**
     * Detects unassigned items in progress.
     */
    private List<BottleneckItem> detectUnassignedItems(List<SpecificationItem> items) {
        return items.stream()
                .filter(item -> "IN_PROGRESS".equals(item.getPhase()))
                .filter(item -> item.getAssignee() == null || item.getAssignee().isBlank())
                .map(item -> createBottleneckItem(
                        item,
                        SpecificationBottleneckType.UNASSIGNED_ITEM,
                        null,
                        null))
                .toList();
    }

    /**
     * Detects analysis-level bottlenecks.
     */
    private List<BottleneckSummary> detectAnalysisBottlenecks(List<SpecificationItem> items, PolicyConfig policy) {
        List<BottleneckSummary> summaries = new ArrayList<>();

        // High WIP detection
        long inProgressCount = items.stream().filter(i -> "IN_PROGRESS".equals(i.getPhase())).count();
        if (inProgressCount > 10) { // Default threshold
            summaries.add(BottleneckSummary.builder()
                    .type(SpecificationBottleneckType.HIGH_WIP)
                    .title(messageResolver.resolve(SpecificationBottleneckType.HIGH_WIP.getTitleKey(), "High WIP"))
                    .description(messageResolver.resolve(SpecificationBottleneckType.HIGH_WIP.getDescriptionKey(), ""))
                    .value(inProgressCount)
                    .unit("items")
                    .build());
        }

        // High defect rate detection
        long totalItems = items.size();
        long defectCount = items.stream().filter(SpecificationItem::isDefect).count();
        if (totalItems > 0) {
            double defectRate = (defectCount * 100.0) / totalItems;
            if (defectRate > 20) { // More than 20% defects
                summaries.add(BottleneckSummary.builder()
                        .type(SpecificationBottleneckType.HIGH_DEFECT_RATE)
                        .title(messageResolver.resolve(SpecificationBottleneckType.HIGH_DEFECT_RATE.getTitleKey(), "High Defect Rate"))
                        .description(messageResolver.resolve(SpecificationBottleneckType.HIGH_DEFECT_RATE.getDescriptionKey(), ""))
                        .value((long) defectRate)
                        .unit("%")
                        .build());
            }
        }

        return summaries;
    }

    private double calculateDaysStuck(SpecificationItem item) {
        if (item.getUpdatedAt() == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(item.getUpdatedAt(), Instant.now());
    }

    private double calculateDaysSinceUpdate(SpecificationItem item) {
        if (item.getUpdatedAt() == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(item.getUpdatedAt(), Instant.now());
    }

    private BottleneckItem createBottleneckItem(
            SpecificationItem item,
            SpecificationBottleneckType type,
            Double value,
            String unit) {
        return BottleneckItem.builder()
                .itemId(item.getId())
                .itemKey(item.getKey())
                .itemTitle(item.getTitle())
                .itemType(item.getType())
                .itemState(item.getState())
                .itemPhase(item.getPhase())
                .webUrl(item.getWebUrl())
                .bottleneckType(type)
                .title(messageResolver.resolve(type.getTitleKey(), type.name()))
                .description(messageResolver.resolve(type.getDescriptionKey(), ""))
                .value(value)
                .unit(unit)
                .build();
    }

    /**
     * Detects bottlenecks and persists results to database.
     * This enables historical data and trend analysis.
     *
     * @param analysisId the analysis ID
     * @param dateRangeStart start of the date range
     * @param dateRangeEnd end of the date range
     * @return response containing all detected bottlenecks
     */
    @Transactional
    public SpecificationBottleneckResponse detectAndPersist(
            UUID analysisId, 
            Instant dateRangeStart, 
            Instant dateRangeEnd) {
        
        // First, delete existing results for this date range
        resultRepository.deleteByAnalysisIdAndDateRange(analysisId, dateRangeStart, dateRangeEnd);
        
        // Detect bottlenecks
        SpecificationBottleneckResponse response = detectBottlenecks(analysisId);
        
        // Convert and save results
        List<SpecificationBottleneckDetectionResult> results = new ArrayList<>();
        Instant detectedAt = Instant.now();
        
        for (BottleneckItem item : response.itemBottlenecks()) {
            results.add(SpecificationBottleneckDetectionResult.builder()
                    .id(UUID.randomUUID())
                    .analysisId(analysisId)
                    .ruleCode(item.bottleneckType().name())
                    .severity(determineSeverityFromItem(item))
                    .rootCauseMessage(item.description())
                    .subjectType("ITEM")
                    .subjectId(item.itemId().toString())
                    .affectedCount(1)
                    .detectedAt(detectedAt)
                    .dateRangeStart(dateRangeStart)
                    .dateRangeEnd(dateRangeEnd)
                    .build());
        }
        
        for (BottleneckSummary summary : response.analysisSummaries()) {
            results.add(SpecificationBottleneckDetectionResult.builder()
                    .id(UUID.randomUUID())
                    .analysisId(analysisId)
                    .ruleCode(summary.type().name())
                    .severity(determineSeverityFromSummary(summary))
                    .rootCauseMessage(summary.description())
                    .subjectType("ANALYSIS")
                    .subjectId(analysisId.toString())
                    .affectedCount(summary.value() != null ? summary.value().intValue() : 0)
                    .detectedAt(detectedAt)
                    .dateRangeStart(dateRangeStart)
                    .dateRangeEnd(dateRangeEnd)
                    .build());
        }
        
        resultRepository.saveAll(results);
        log.info("Persisted {} bottleneck results for analysis {}", results.size(), analysisId);
        
        return response;
    }
    
    private String determineSeverityFromItem(BottleneckItem item) {
        return switch (item.bottleneckType()) {
            case ZOMBIE_ITEM -> item.value() != null && item.value() > 30 ? "CRITICAL" : "WARNING";
            case STALE_ITEM -> item.value() != null && item.value() > 14 ? "WARNING" : "INFO";
            case PING_PONG_ITEM -> item.value() != null && item.value() > 5 ? "CRITICAL" : "WARNING";
            case LONG_CYCLE_TIME -> item.value() != null && item.value() > 14 ? "CRITICAL" : "WARNING";
            case UNASSIGNED_ITEM -> "WARNING";
            default -> "INFO";
        };
    }
    
    private String determineSeverityFromSummary(BottleneckSummary summary) {
        return switch (summary.type()) {
            case HIGH_WIP -> summary.value() != null && summary.value() > 20 ? "CRITICAL" : "WARNING";
            case HIGH_DEFECT_RATE -> summary.value() != null && summary.value() > 30 ? "CRITICAL" : "WARNING";
            case BLOCKED_RATIO -> summary.value() != null && summary.value() > 20 ? "CRITICAL" : "WARNING";
            default -> "INFO";
        };
    }

    // DTOs
    @Builder
    public record SpecificationBottleneckResponse(
            UUID analysisId,
            List<BottleneckItem> itemBottlenecks,
            List<BottleneckSummary> analysisSummaries,
            int totalItemBottlenecks
    ) {}

    @Builder
    public record BottleneckItem(
            UUID itemId,
            String itemKey,
            String itemTitle,
            String itemType,
            String itemState,
            String itemPhase,
            String webUrl,
            SpecificationBottleneckType bottleneckType,
            String title,
            String description,
            Double value,
            String unit
    ) {}

    @Builder
    public record BottleneckSummary(
            SpecificationBottleneckType type,
            String title,
            String description,
            Long value,
            String unit
    ) {}
}
