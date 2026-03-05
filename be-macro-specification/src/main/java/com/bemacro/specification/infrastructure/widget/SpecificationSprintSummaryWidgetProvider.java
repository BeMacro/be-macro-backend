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

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Scorecard widget provider for sprint summary.
 * Shows the most recent sprint's completed points and item counts.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationSprintSummaryWidgetProvider extends AbstractSpecificationWidgetProvider<ScorecardWidgetData> {

    public SpecificationSprintSummaryWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.SPRINT_SUMMARY;
    }

    @Override
    public ScorecardWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Group items by sprintName, skipping items with null sprintName
        Map<String, List<SpecificationItem>> itemsBySprint = items.stream()
                .filter(item -> item.getSprintName() != null)
                .collect(Collectors.groupingBy(SpecificationItem::getSprintName));

        if (itemsBySprint.isEmpty()) {
            return ScorecardWidgetData.builder()
                    .value(ComparisonValue.builder()
                            .current(0.0)
                            .direction(TrendDirection.STABLE)
                            .build())
                    .description("No sprint data available")
                    .build();
        }

        // Find the most recent sprint by picking the one with the newest item (by updatedAt)
        String mostRecentSprint = itemsBySprint.entrySet().stream()
                .max(Comparator.comparing(entry -> entry.getValue().stream()
                        .map(SpecificationItem::getUpdatedAt)
                        .filter(Objects::nonNull)
                        .max(Instant::compareTo)
                        .orElse(Instant.EPOCH)))
                .map(Map.Entry::getKey)
                .orElse(null);

        List<SpecificationItem> sprintItems = itemsBySprint.get(mostRecentSprint);

        int committedItems = sprintItems.size();
        int completedItems = (int) sprintItems.stream()
                .filter(item -> "DONE".equalsIgnoreCase(item.getPhase()))
                .count();

        double committedPoints = sprintItems.stream()
                .filter(item -> item.getStoryPoints() != null)
                .mapToDouble(SpecificationItem::getStoryPoints)
                .sum();

        double completedPoints = sprintItems.stream()
                .filter(item -> "DONE".equalsIgnoreCase(item.getPhase()))
                .filter(item -> item.getStoryPoints() != null)
                .mapToDouble(SpecificationItem::getStoryPoints)
                .sum();

        ComparisonValue value = ComparisonValue.builder()
                .current(completedPoints)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        String description = String.format("Sprint: %s | Items: %d/%d | Points: %.0f/%.0f",
                mostRecentSprint, completedItems, committedItems, completedPoints, committedPoints);

        log.debug("SprintSummary: analysisId={}, sprint={}, completed={}/{}",
                request.getAnalysisId(), mostRecentSprint, completedItems, committedItems);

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
        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Same sprint logic as getData: find most recent sprint
        Map<String, List<SpecificationItem>> itemsBySprint = items.stream()
                .filter(item -> item.getSprintName() != null)
                .collect(Collectors.groupingBy(SpecificationItem::getSprintName));

        String mostRecentSprint = itemsBySprint.entrySet().stream()
                .max(Comparator.comparing(entry -> entry.getValue().stream()
                        .map(SpecificationItem::getUpdatedAt)
                        .filter(Objects::nonNull)
                        .max(Instant::compareTo)
                        .orElse(Instant.EPOCH)))
                .map(Map.Entry::getKey)
                .orElse(null);

        List<SpecificationItem> sprintItems = mostRecentSprint != null
                ? itemsBySprint.get(mostRecentSprint)
                : List.of();

        return buildDetailTable(sprintItems, request, List.of(
                col("key", "Key"), col("title", "Title"), col("phase", "Phase"),
                col("state", "State"), col("storyPoints", "Story Points"),
                col("sprintName", "Sprint"), col("assignee", "Assignee")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("phase", item.getPhase());
            row.put("state", item.getState());
            row.put("storyPoints", item.getStoryPoints());
            row.put("sprintName", item.getSprintName());
            row.put("assignee", item.getAssignee());
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.SPRINT_SUMMARY.getFullType())
                .title(SpecificationWidgetType.SPRINT_SUMMARY.getTitle())
                .description(SpecificationWidgetType.SPRINT_SUMMARY.getDescription())
                .visualizationType("METRIC")
                .build();
    }
}
