package com.bemacro.specification.application.service.bottleneck;

import com.bemacro.specification.application.service.bottleneck.dto.SpecificationBottleneckType;
import com.bemacro.specification.domain.entity.PolicyConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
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
 * @author Ömer Karabaş
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SpecificationBottleneckDetectionService {

    private final SpecificationAnalysisRepository analysisRepository;
    private final SpecificationItemRepository itemRepository;
    private final SpecificationBottleneckMessageResolver messageResolver;

    /**
     * Detects all bottlenecks for the given analysis.
     *
     * @param analysisId the analysis ID
     * @return response containing all detected bottlenecks
     */
    @Transactional(readOnly = true)
    public SpecificationBottleneckResponse detectBottlenecks(UUID analysisId) {
        SpecificationAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + analysisId));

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
                    .title(messageResolver.getTitle(SpecificationBottleneckType.HIGH_WIP))
                    .description(messageResolver.getDescription(SpecificationBottleneckType.HIGH_WIP))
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
                        .title(messageResolver.getTitle(SpecificationBottleneckType.HIGH_DEFECT_RATE))
                        .description(messageResolver.getDescription(SpecificationBottleneckType.HIGH_DEFECT_RATE))
                        .value((long) defectRate)
                        .unit("%")
                        .build());
            }
        }

        return summaries;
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
                .title(messageResolver.getTitle(type))
                .description(messageResolver.getDescription(type))
                .value(value)
                .unit(unit)
                .build();
    }

    private double calculateDaysStuck(SpecificationItem item) {
        if (item.getUpdatedAt() == null) return 0;
        long hours = ChronoUnit.HOURS.between(item.getUpdatedAt(), Instant.now());
        return hours / 24.0;
    }

    private double calculateDaysSinceUpdate(SpecificationItem item) {
        if (item.getUpdatedAt() == null) return 0;
        long hours = ChronoUnit.HOURS.between(item.getUpdatedAt(), Instant.now());
        return hours / 24.0;
    }

    // === Response DTOs ===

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
