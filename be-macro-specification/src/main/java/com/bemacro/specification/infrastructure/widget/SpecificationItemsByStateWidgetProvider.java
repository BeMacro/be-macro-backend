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
 * Chart widget provider for items grouped by workflow state.
 * Returns pie chart data showing distribution across states.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationItemsByStateWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    public SpecificationItemsByStateWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.ITEMS_BY_STATE;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItems(request);

        // Group by state -> list of item keys
        Map<String, List<String>> stateKeys = items.stream()
                .filter(item -> item.getState() != null && item.getKey() != null)
                .collect(Collectors.groupingBy(
                        SpecificationItem::getState,
                        LinkedHashMap::new,
                        Collectors.mapping(SpecificationItem::getKey, Collectors.toList())
                ));

        // Convert to chart data format with itemKeys
        List<Map<String, Object>> data = new ArrayList<>();
        stateKeys.forEach((state, keys) -> {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("name", state);
            point.put("value", (long) keys.size());
            point.put("itemKeys", keys);
            data.add(point);
        });

        // Sort by count descending, limit to top 10
        data.sort((a, b) -> Long.compare(
                ((Number) b.get("value")).longValue(),
                ((Number) a.get("value")).longValue()
        ));

        List<Map<String, Object>> topStates = data.stream()
                .limit(10)
                .collect(Collectors.toList());

        log.debug("ItemsByState: analysisId={}, states={}", request.getAnalysisId(), topStates.size());

        return ChartWidgetData.builder()
                .data(topStates)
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
                col("key", "Key"), col("title", "Title"), col("state", "State"),
                col("type", "Type"), col("phase", "Phase"),
                col("cycleTimeDays", "Cycle Time (days)"), col("assignee", "Assignee")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("state", item.getState());
            row.put("type", item.getType());
            row.put("phase", item.getPhase());
            row.put("cycleTimeDays", item.getCycleTimeDays());
            row.put("assignee", item.getAssignee());
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.ITEMS_BY_STATE.getFullType())
                .title(SpecificationWidgetType.ITEMS_BY_STATE.getTitle())
                .description(SpecificationWidgetType.ITEMS_BY_STATE.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
