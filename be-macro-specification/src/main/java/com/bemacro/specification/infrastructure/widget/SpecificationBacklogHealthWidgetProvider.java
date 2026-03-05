package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Scorecard widget provider for backlog health metrics.
 * Shows total backlog items, estimation percentage, unassigned count, and average age.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationBacklogHealthWidgetProvider extends AbstractSpecificationWidgetProvider<ScorecardWidgetData> {

    public SpecificationBacklogHealthWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.BACKLOG_HEALTH;
    }

    @Override
    public ScorecardWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Filter items in BACKLOG phase
        List<SpecificationItem> backlogItems = items.stream()
                .filter(item -> "BACKLOG".equalsIgnoreCase(item.getPhase()))
                .toList();

        int totalItems = backlogItems.size();

        if (totalItems == 0) {
            ComparisonValue value = ComparisonValue.builder()
                    .current(0)
                    .previous(null)
                    .changePercentage(null)
                    .direction(TrendDirection.STABLE)
                    .build();

            return ScorecardWidgetData.builder()
                    .value(value)
                    .description("Estimated: 0% | Unassigned: 0 | Avg Age: 0 days")
                    .build();
        }

        // Estimated percentage: items with storyPoints != null
        long estimatedCount = backlogItems.stream()
                .filter(item -> item.getStoryPoints() != null)
                .count();
        double estimatedPercentage = Math.round((double) estimatedCount / totalItems * 100.0);

        // Unassigned count
        long unassignedCount = backlogItems.stream()
                .filter(item -> item.getAssignee() == null)
                .count();

        // Average time in backlog
        double avgTimeInBacklog = backlogItems.stream()
                .filter(item -> item.getTimeInBacklogDays() != null)
                .mapToDouble(SpecificationItem::getTimeInBacklogDays)
                .average()
                .orElse(0.0);

        // If timeInBacklogDays is not available, fall back to createdAt-based calculation
        if (avgTimeInBacklog == 0.0) {
            Instant now = Instant.now();
            avgTimeInBacklog = backlogItems.stream()
                    .filter(item -> item.getCreatedAt() != null)
                    .mapToLong(item -> Duration.between(item.getCreatedAt(), now).toDays())
                    .average()
                    .orElse(0.0);
        }

        long roundedAvgAge = Math.round(avgTimeInBacklog);

        ComparisonValue value = ComparisonValue.builder()
                .current(totalItems)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        String description = String.format("Estimated: %.0f%% | Unassigned: %d | Avg Age: %d days",
                estimatedPercentage, unassignedCount, roundedAvgAge);

        log.debug("BacklogHealth: analysisId={}, total={}, estimated={}%, unassigned={}, avgAge={}d",
                request.getAnalysisId(), totalItems, estimatedPercentage, unassignedCount, roundedAvgAge);

        return ScorecardWidgetData.builder()
                .value(value)
                .description(description)
                .build();
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(SpecificationWidgetRequest request) {
        validateRequest(request);
        Instant now = Instant.now();
        List<SpecificationItem> items = fetchItemsWithFilters(request).stream()
                .filter(item -> "BACKLOG".equalsIgnoreCase(item.getPhase()))
                .toList();

        return buildDetailTable(items, request, List.of(
                col("key", "Key"), col("title", "Title"), col("type", "Type"),
                col("storyPoints", "Story Points"), col("assignee", "Assignee"),
                col("ageDays", "Age (days)")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("type", item.getType());
            row.put("storyPoints", item.getStoryPoints());
            row.put("assignee", item.getAssignee());
            Double age = item.getTimeInBacklogDays();
            if (age == null && item.getCreatedAt() != null) {
                age = (double) Duration.between(item.getCreatedAt(), now).toDays();
            }
            row.put("ageDays", age != null ? Math.round(age) : null);
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.BACKLOG_HEALTH.getFullType())
                .title(SpecificationWidgetType.BACKLOG_HEALTH.getTitle())
                .description(SpecificationWidgetType.BACKLOG_HEALTH.getDescription())
                .visualizationType("METRIC")
                .build();
    }
}
