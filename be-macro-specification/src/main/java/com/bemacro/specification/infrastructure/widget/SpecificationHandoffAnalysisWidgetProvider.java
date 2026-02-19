package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.response.ChartWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Chart widget provider for handoff analysis.
 * Uses regressionCount as a proxy for handoffs and creates a distribution histogram
 * showing the correlation between handoff count and average cycle time.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationHandoffAnalysisWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    private static final String[] BUCKET_LABELS = {"0-1", "2-3", "4-5", "6+"};
    private static final int[][] BUCKET_RANGES = {{0, 1}, {2, 3}, {4, 5}, {6, Integer.MAX_VALUE}};

    public SpecificationHandoffAnalysisWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.HANDOFF_ANALYSIS;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Filter to items with regressionCount data
        List<SpecificationItem> itemsWithData = items.stream()
                .filter(item -> item.getRegressionCount() != null)
                .toList();

        List<Map<String, Object>> data = new ArrayList<>();

        for (int i = 0; i < BUCKET_LABELS.length; i++) {
            String label = BUCKET_LABELS[i];
            int min = BUCKET_RANGES[i][0];
            int max = BUCKET_RANGES[i][1];

            List<SpecificationItem> bucketItems = itemsWithData.stream()
                    .filter(item -> item.getRegressionCount() >= min && item.getRegressionCount() <= max)
                    .toList();

            long count = bucketItems.size();

            double avgCycleTime = bucketItems.stream()
                    .filter(item -> item.getCycleTimeDays() != null)
                    .mapToDouble(SpecificationItem::getCycleTimeDays)
                    .average()
                    .orElse(0.0);

            data.add(Map.of(
                    "handoffs", label,
                    "count", count,
                    "avgCycleTime", Math.round(avgCycleTime * 100.0) / 100.0
            ));
        }

        log.debug("HandoffAnalysis: analysisId={}, itemsWithData={}", request.getAnalysisId(), itemsWithData.size());

        return ChartWidgetData.builder()
                .data(data)
                .xField("handoffs")
                .yField("count")
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.HANDOFF_ANALYSIS.getFullType())
                .title(SpecificationWidgetType.HANDOFF_ANALYSIS.getTitle())
                .description(SpecificationWidgetType.HANDOFF_ANALYSIS.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
