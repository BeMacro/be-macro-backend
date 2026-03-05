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

import java.util.*;
import java.util.stream.Collectors;

/**
 * Chart widget provider for estimation accuracy by story point size.
 * Groups DONE items by story point value and calculates the completion ratio for each.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationEstimationAccuracyWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    private static final List<Double> SP_BUCKETS = List.of(1.0, 2.0, 3.0, 5.0, 8.0, 13.0);

    public SpecificationEstimationAccuracyWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.ESTIMATION_ACCURACY;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Filter to items with story points in the defined buckets
        List<SpecificationItem> itemsWithSp = items.stream()
                .filter(item -> item.getStoryPoints() != null)
                .filter(item -> SP_BUCKETS.contains(item.getStoryPoints()))
                .collect(Collectors.toList());

        // Group all items by story point value
        Map<Double, List<SpecificationItem>> allByPoints = itemsWithSp.stream()
                .collect(Collectors.groupingBy(SpecificationItem::getStoryPoints));

        // Group DONE items by story point value
        Map<Double, Long> doneByPoints = itemsWithSp.stream()
                .filter(item -> "DONE".equalsIgnoreCase(item.getPhase()))
                .collect(Collectors.groupingBy(SpecificationItem::getStoryPoints, Collectors.counting()));

        List<Map<String, Object>> data = new ArrayList<>();

        for (Double sp : SP_BUCKETS) {
            List<SpecificationItem> group = allByPoints.get(sp);
            if (group == null || group.isEmpty()) {
                continue;
            }

            long totalInGroup = group.size();
            long doneInGroup = doneByPoints.getOrDefault(sp, 0L);
            double accuracy = (double) doneInGroup / totalInGroup;

            Map<String, Object> point = new LinkedHashMap<>();
            point.put("points", sp.intValue());
            point.put("accuracy", Math.round(accuracy * 100.0) / 100.0);
            data.add(point);
        }

        log.debug("EstimationAccuracy: analysisId={}, buckets={}", request.getAnalysisId(), data.size());

        return ChartWidgetData.builder()
                .data(data)
                .xField("points")
                .yField("accuracy")
                .build();
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(SpecificationWidgetRequest request) {
        validateRequest(request);
        List<SpecificationItem> items = fetchItemsWithFilters(request).stream()
                .filter(item -> item.getStoryPoints() != null)
                .collect(Collectors.toList());

        return buildDetailTable(items, request, List.of(
                col("key", "Key"), col("title", "Title"), col("type", "Type"),
                col("storyPoints", "Story Points"), col("phase", "Phase"),
                col("cycleTimeDays", "Cycle Time (days)"), col("assignee", "Assignee")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("type", item.getType());
            row.put("storyPoints", item.getStoryPoints());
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
                .type(SpecificationWidgetType.ESTIMATION_ACCURACY.getFullType())
                .title(SpecificationWidgetType.ESTIMATION_ACCURACY.getTitle())
                .description(SpecificationWidgetType.ESTIMATION_ACCURACY.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
