package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.PolicyConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import static com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;

/**
 * Table widget showing zombie items: very old items with no recent activity
 * that are not yet completed. Uses zombieThresholdDays and staleThresholdDays
 * from the analysis PolicyConfig.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationZombieItemsWidgetProvider extends AbstractSpecificationWidgetProvider<TableWidgetData> {

    private static final int DEFAULT_ZOMBIE_THRESHOLD_DAYS = 14;
    private static final int DEFAULT_STALE_THRESHOLD_DAYS = 7;

    public SpecificationZombieItemsWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.ZOMBIE_ITEMS;
    }

    @Override
    public TableWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        SpecificationAnalysis analysis = getAnalysis(request.getAnalysisId());
        PolicyConfig policyConfig = analysis.getPolicyConfig();

        int zombieThresholdDays = (policyConfig != null && policyConfig.getZombieThresholdDays() != null)
                ? policyConfig.getZombieThresholdDays()
                : DEFAULT_ZOMBIE_THRESHOLD_DAYS;
        int staleThresholdDays = (policyConfig != null && policyConfig.getStaleThresholdDays() != null)
                ? policyConfig.getStaleThresholdDays()
                : DEFAULT_STALE_THRESHOLD_DAYS;

        List<SpecificationItem> items = fetchItemsWithFilters(request);
        Instant now = Instant.now();

        // Filter zombie items:
        // 1. Not in DONE phase
        // 2. Total days open (createdAt to now) > zombieThresholdDays
        // 3. Days since last activity (updatedAt) > staleThresholdDays
        List<SpecificationItem> zombieItems = items.stream()
                .filter(item -> !"DONE".equalsIgnoreCase(item.getPhase()))
                .filter(item -> item.getCreatedAt() != null)
                .filter(item -> {
                    long totalDaysOpen = Duration.between(item.getCreatedAt(), now).toDays();
                    return totalDaysOpen > zombieThresholdDays;
                })
                .filter(item -> {
                    if (item.getUpdatedAt() == null) return true;
                    long daysSinceActivity = Duration.between(item.getUpdatedAt(), now).toDays();
                    return daysSinceActivity > staleThresholdDays;
                })
                .sorted(Comparator.comparing(
                        (SpecificationItem item) -> Duration.between(item.getCreatedAt(), now).toDays(),
                        Comparator.reverseOrder()))
                .collect(Collectors.toList());

        int totalCount = zombieItems.size();

        // Apply pagination
        zombieItems = applyItemPagination(zombieItems, request);

        List<Map<String, Object>> rows = zombieItems.stream()
                .map(item -> {
                    long totalDaysOpen = Duration.between(item.getCreatedAt(), now).toDays();

                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("key", item.getKey());
                    row.put("title", item.getTitle());
                    row.put("state", item.getState());
                    row.put("phase", item.getPhase());
                    row.put("assignee", item.getAssignee());
                    row.put("totalDaysOpen", totalDaysOpen);
                    row.put("lastActivity", item.getUpdatedAt());
                    row.put("webUrl", item.getWebUrl());
                    return row;
                })
                .collect(Collectors.toList());

        log.debug("ZombieItems: analysisId={}, zombieThreshold={}d, staleThreshold={}d, total={}, returned={}",
                request.getAnalysisId(), zombieThresholdDays, staleThresholdDays, totalCount, rows.size());

        return TableWidgetData.builder()
                .rows(rows)
                .total(totalCount)
                .columns(getColumns())
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.ZOMBIE_ITEMS.getFullType())
                .title(SpecificationWidgetType.ZOMBIE_ITEMS.getTitle())
                .description(SpecificationWidgetType.ZOMBIE_ITEMS.getDescription())
                .visualizationType("TABLE")
                .build();
    }

    private List<ColumnDef> getColumns() {
        return List.of(
                ColumnDef.builder().key("key").dataIndex("key").title("Key").sorter(true).build(),
                ColumnDef.builder().key("title").dataIndex("title").title("Title").sorter(true).build(),
                ColumnDef.builder().key("state").dataIndex("state").title("State").sorter(true).build(),
                ColumnDef.builder().key("totalDaysOpen").dataIndex("totalDaysOpen").title("Total Days Open").sorter(true).build(),
                ColumnDef.builder().key("lastActivity").dataIndex("lastActivity").title("Last Activity").sorter(true).build(),
                ColumnDef.builder().key("assignee").dataIndex("assignee").title("Assignee").sorter(true).build()
        );
    }
}
