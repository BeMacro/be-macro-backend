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
 * Chart widget provider for cycle time distribution.
 * Shows a histogram of cycle times across DONE items in configurable buckets.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationCycleTimeDistributionWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    private static final String[] BUCKET_LABELS = {"0-1", "1-2", "2-3", "3-5", "5-7", "7+"};
    private static final double[][] BUCKET_RANGES = {{0, 1}, {1, 2}, {2, 3}, {3, 5}, {5, 7}, {7, Double.MAX_VALUE}};

    public SpecificationCycleTimeDistributionWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.CYCLE_TIME_DISTRIBUTION;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Filter to DONE items with cycleTimeDays data
        List<SpecificationItem> doneItems = items.stream()
                .filter(item -> "DONE".equalsIgnoreCase(item.getPhase()))
                .filter(item -> item.getCycleTimeDays() != null)
                .toList();

        List<Map<String, Object>> data = new ArrayList<>();

        for (int i = 0; i < BUCKET_LABELS.length; i++) {
            String label = BUCKET_LABELS[i];
            double min = BUCKET_RANGES[i][0];
            double max = BUCKET_RANGES[i][1];

            long count = doneItems.stream()
                    .filter(item -> item.getCycleTimeDays() >= min && item.getCycleTimeDays() < max)
                    .count();

            data.add(Map.of("range", label, "count", count));
        }

        log.debug("CycleTimeDistribution: analysisId={}, doneItems={}", request.getAnalysisId(), doneItems.size());

        return ChartWidgetData.builder()
                .data(data)
                .xField("range")
                .yField("count")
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
                .filter(item -> "DONE".equalsIgnoreCase(item.getPhase()))
                .filter(item -> item.getCycleTimeDays() != null)
                .collect(Collectors.toList());

        return buildDetailTable(items, request, List.of(
                col("key", "Key"), col("title", "Title"), col("type", "Type"),
                col("cycleTimeDays", "Cycle Time (days)"), col("state", "State"),
                col("assignee", "Assignee"), col("resolvedAt", "Resolved")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("type", item.getType());
            row.put("cycleTimeDays", item.getCycleTimeDays());
            row.put("state", item.getState());
            row.put("assignee", item.getAssignee());
            row.put("resolvedAt", item.getResolvedAt());
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.CYCLE_TIME_DISTRIBUTION.getFullType())
                .title(SpecificationWidgetType.CYCLE_TIME_DISTRIBUTION.getTitle())
                .description(SpecificationWidgetType.CYCLE_TIME_DISTRIBUTION.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
