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

import java.util.*;
import java.util.stream.Collectors;

import static com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;

/**
 * Table widget showing items with high regression count (ping-pong items).
 * Uses the pingPongThreshold from the analysis PolicyConfig to determine the threshold.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationPingPongItemsWidgetProvider extends AbstractSpecificationWidgetProvider<TableWidgetData> {

    private static final int DEFAULT_PING_PONG_THRESHOLD = 3;

    public SpecificationPingPongItemsWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.PING_PONG_ITEMS;
    }

    @Override
    public TableWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        SpecificationAnalysis analysis = getAnalysis(request.getAnalysisId());
        PolicyConfig policyConfig = analysis.getPolicyConfig();
        int threshold = (policyConfig != null && policyConfig.getPingPongThreshold() != null)
                ? policyConfig.getPingPongThreshold()
                : DEFAULT_PING_PONG_THRESHOLD;

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Filter items exceeding the ping-pong threshold
        List<SpecificationItem> pingPongItems = items.stream()
                .filter(item -> item.getRegressionCount() != null && item.getRegressionCount() >= threshold)
                .sorted(Comparator.comparing(SpecificationItem::getRegressionCount, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

        int totalCount = pingPongItems.size();

        // Apply pagination
        pingPongItems = applyItemPagination(pingPongItems, request);

        List<Map<String, Object>> rows = pingPongItems.stream()
                .map(item -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("key", item.getKey());
                    row.put("title", item.getTitle());
                    row.put("type", item.getType());
                    row.put("state", item.getState());
                    row.put("assignee", item.getAssignee());
                    row.put("regressionCount", item.getRegressionCount());
                    row.put("cycleTimeDays", item.getCycleTimeDays());
                    row.put("webUrl", item.getWebUrl());
                    return row;
                })
                .collect(Collectors.toList());

        log.debug("PingPongItems: analysisId={}, threshold={}, total={}, returned={}",
                request.getAnalysisId(), threshold, totalCount, rows.size());

        return TableWidgetData.builder()
                .rows(rows)
                .total(totalCount)
                .columns(getColumns())
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.PING_PONG_ITEMS.getFullType())
                .title(SpecificationWidgetType.PING_PONG_ITEMS.getTitle())
                .description(SpecificationWidgetType.PING_PONG_ITEMS.getDescription())
                .visualizationType("TABLE")
                .build();
    }

    private List<ColumnDef> getColumns() {
        return List.of(
                ColumnDef.builder().key("key").dataIndex("key").title("Key").sorter(true).build(),
                ColumnDef.builder().key("title").dataIndex("title").title("Title").sorter(true).build(),
                ColumnDef.builder().key("type").dataIndex("type").title("Type").sorter(true).build(),
                ColumnDef.builder().key("state").dataIndex("state").title("State").sorter(true).build(),
                ColumnDef.builder().key("assignee").dataIndex("assignee").title("Assignee").sorter(true).build(),
                ColumnDef.builder().key("regressionCount").dataIndex("regressionCount").title("Regressions").sorter(true).build(),
                ColumnDef.builder().key("cycleTimeDays").dataIndex("cycleTimeDays").title("Cycle Time (days)").sorter(true).build()
        );
    }
}
