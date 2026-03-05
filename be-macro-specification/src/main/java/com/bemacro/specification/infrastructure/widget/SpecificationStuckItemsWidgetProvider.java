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
 * Table widget showing items stuck in the IN_PROGRESS phase beyond the stale threshold.
 * Considers both timeInProgressDays and days since last activity (updatedAt).
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationStuckItemsWidgetProvider extends AbstractSpecificationWidgetProvider<TableWidgetData> {

    private static final int DEFAULT_STALE_THRESHOLD_DAYS = 7;

    public SpecificationStuckItemsWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.STUCK_ITEMS;
    }

    @Override
    public TableWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        SpecificationAnalysis analysis = getAnalysis(request.getAnalysisId());
        PolicyConfig policyConfig = analysis.getPolicyConfig();
        int staleThresholdDays = (policyConfig != null && policyConfig.getStaleThresholdDays() != null)
                ? policyConfig.getStaleThresholdDays()
                : DEFAULT_STALE_THRESHOLD_DAYS;

        List<SpecificationItem> items = fetchItemsWithFilters(request);
        Instant now = Instant.now();

        // Filter: IN_PROGRESS phase and timeInProgressDays > threshold
        List<SpecificationItem> stuckItems = items.stream()
                .filter(item -> "IN_PROGRESS".equalsIgnoreCase(item.getPhase()))
                .filter(item -> item.getTimeInProgressDays() != null && item.getTimeInProgressDays() > staleThresholdDays)
                .sorted(Comparator.comparing(SpecificationItem::getTimeInProgressDays, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

        int totalCount = stuckItems.size();

        // Apply pagination
        stuckItems = applyItemPagination(stuckItems, request);

        List<Map<String, Object>> rows = stuckItems.stream()
                .map(item -> {
                    long daysSinceActivity = item.getUpdatedAt() != null
                            ? Duration.between(item.getUpdatedAt(), now).toDays()
                            : 0L;

                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("key", item.getKey());
                    row.put("title", item.getTitle());
                    row.put("state", item.getState());
                    row.put("daysInColumn", item.getTimeInProgressDays() != null
                            ? Math.round(item.getTimeInProgressDays() * 100.0) / 100.0
                            : null);
                    row.put("daysSinceActivity", daysSinceActivity);
                    row.put("assignee", item.getAssignee());
                    row.put("webUrl", item.getWebUrl());
                    return row;
                })
                .collect(Collectors.toList());

        log.debug("StuckItems: analysisId={}, threshold={}d, total={}, returned={}",
                request.getAnalysisId(), staleThresholdDays, totalCount, rows.size());

        return TableWidgetData.builder()
                .rows(rows)
                .total(totalCount)
                .columns(getColumns())
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.STUCK_ITEMS.getFullType())
                .title(SpecificationWidgetType.STUCK_ITEMS.getTitle())
                .description(SpecificationWidgetType.STUCK_ITEMS.getDescription())
                .visualizationType("TABLE")
                .build();
    }

    private List<ColumnDef> getColumns() {
        return List.of(
                ColumnDef.builder().key("key").dataIndex("key").title("Key").sorter(true).build(),
                ColumnDef.builder().key("title").dataIndex("title").title("Title").sorter(true).build(),
                ColumnDef.builder().key("state").dataIndex("state").title("State").sorter(true).build(),
                ColumnDef.builder().key("daysInColumn").dataIndex("daysInColumn").title("Days in Column").sorter(true).build(),
                ColumnDef.builder().key("daysSinceActivity").dataIndex("daysSinceActivity").title("Days Since Activity").sorter(true).build(),
                ColumnDef.builder().key("assignee").dataIndex("assignee").title("Assignee").sorter(true).build()
        );
    }
}
