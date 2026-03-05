package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Chart widget provider for items grouped by type (Bug, Story, Task, etc.).
 * Returns pie chart data with itemKeys per data point for drill-down.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationItemsByTypeWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    public SpecificationItemsByTypeWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.ITEMS_BY_TYPE;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItems(request);

        // Group by type -> list of item keys
        Map<String, List<String>> typeKeys = items.stream()
                .filter(item -> item.getType() != null && item.getKey() != null)
                .collect(Collectors.groupingBy(
                        SpecificationItem::getType,
                        LinkedHashMap::new,
                        Collectors.mapping(SpecificationItem::getKey, Collectors.toList())
                ));

        List<Map<String, Object>> data = new ArrayList<>();
        typeKeys.forEach((type, keys) -> {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("name", type);
            point.put("value", (long) keys.size());
            point.put("itemKeys", keys);
            data.add(point);
        });

        // Sort by count descending
        data.sort((a, b) -> Long.compare(
                ((Number) b.get("value")).longValue(),
                ((Number) a.get("value")).longValue()
        ));

        log.debug("ItemsByType: analysisId={}, types={}", request.getAnalysisId(), data.size());

        return ChartWidgetData.builder()
                .data(data)
                .angleField("value")
                .colorField("name")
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

        return buildDetailTable(items, request, List.of(
                col("key", "Key"), col("title", "Title"), col("type", "Type"),
                col("state", "State"), col("phase", "Phase"),
                col("storyPoints", "Story Points"), col("assignee", "Assignee")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("type", item.getType());
            row.put("state", item.getState());
            row.put("phase", item.getPhase());
            row.put("storyPoints", item.getStoryPoints());
            row.put("assignee", item.getAssignee());
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.ITEMS_BY_TYPE.getFullType())
                .title(SpecificationWidgetType.ITEMS_BY_TYPE.getTitle())
                .description(SpecificationWidgetType.ITEMS_BY_TYPE.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
