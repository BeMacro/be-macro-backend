package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.PhaseConfig;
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
 * Table widget provider for blocked/waiting items.
 * Shows items whose state matches any wait status from the analysis phase configs,
 * sorted by oldest blocked first.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationBlockedItemsWidgetProvider extends AbstractSpecificationWidgetProvider<TableWidgetData> {

    public SpecificationBlockedItemsWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.BLOCKED_ITEMS;
    }

    @Override
    public TableWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        // Get analysis to find all wait statuses
        SpecificationAnalysis analysis = getAnalysis(request.getAnalysisId());

        Set<String> waitStatuses = analysis.getPhases().stream()
                .map(PhaseConfig::getWaitStatuses)
                .flatMap(Collection::stream)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Filter items whose state is in any wait status
        List<SpecificationItem> blockedItems = items.stream()
                .filter(item -> item.getState() != null
                        && waitStatuses.contains(item.getState().toLowerCase()))
                .collect(Collectors.toList());

        // Sort by updatedAt ASC (oldest blocked first)
        blockedItems.sort(Comparator.comparing(
                SpecificationItem::getUpdatedAt,
                Comparator.nullsLast(Comparator.naturalOrder())));

        int totalCount = blockedItems.size();

        // Apply pagination
        blockedItems = applyItemPagination(blockedItems, request);

        Instant now = Instant.now();

        List<Map<String, Object>> rows = blockedItems.stream()
                .map(item -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("key", item.getKey());
                    row.put("title", item.getTitle());
                    row.put("type", item.getType());
                    row.put("status", item.getState());
                    row.put("priority", item.getPriority());
                    row.put("assignee", item.getAssignee());
                    row.put("daysSinceBlocked", item.getUpdatedAt() != null
                            ? Duration.between(item.getUpdatedAt(), now).toDays()
                            : null);
                    row.put("webUrl", item.getWebUrl());
                    return row;
                })
                .collect(Collectors.toList());

        log.debug("BlockedItems: analysisId={}, waitStatuses={}, total={}, returned={}",
                request.getAnalysisId(), waitStatuses.size(), totalCount, rows.size());

        return TableWidgetData.builder()
                .rows(rows)
                .total(totalCount)
                .columns(getColumns())
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.BLOCKED_ITEMS.getFullType())
                .title(SpecificationWidgetType.BLOCKED_ITEMS.getTitle())
                .description(SpecificationWidgetType.BLOCKED_ITEMS.getDescription())
                .visualizationType("TABLE")
                .build();
    }

    private List<ColumnDef> getColumns() {
        return List.of(
                column("key", "Key", true),
                column("title", "Title", true),
                column("type", "Type", true),
                column("status", "Status", true),
                column("priority", "Priority", true),
                column("assignee", "Assignee", true),
                column("daysSinceBlocked", "Days Since Blocked", true)
        );
    }

    private ColumnDef column(String key, String title, boolean sortable) {
        return ColumnDef.builder()
                .key(key)
                .dataIndex(key)
                .title(title)
                .sorter(sortable)
                .build();
    }
}
