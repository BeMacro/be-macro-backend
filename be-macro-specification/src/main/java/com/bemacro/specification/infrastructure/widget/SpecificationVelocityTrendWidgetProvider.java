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

import java.util.*;
import java.util.stream.Collectors;

/**
 * Chart widget provider for velocity trend (committed vs completed story points per sprint).
 * Returns grouped bar chart data with two series: "Committed" and "Completed".
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationVelocityTrendWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    public SpecificationVelocityTrendWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.VELOCITY_TREND;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Group items by sprintName, skipping items with null sprintName
        Map<String, List<SpecificationItem>> itemsBySprint = items.stream()
                .filter(item -> item.getSprintName() != null)
                .collect(Collectors.groupingBy(
                        SpecificationItem::getSprintName,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        List<Map<String, Object>> data = new ArrayList<>();

        for (Map.Entry<String, List<SpecificationItem>> entry : itemsBySprint.entrySet()) {
            String sprintName = entry.getKey();
            List<SpecificationItem> sprintItems = entry.getValue();

            double committed = sprintItems.stream()
                    .filter(item -> item.getStoryPoints() != null)
                    .mapToDouble(SpecificationItem::getStoryPoints)
                    .sum();

            double completed = sprintItems.stream()
                    .filter(item -> "DONE".equalsIgnoreCase(item.getPhase()))
                    .filter(item -> item.getStoryPoints() != null)
                    .mapToDouble(SpecificationItem::getStoryPoints)
                    .sum();

            data.add(Map.of("sprint", sprintName, "value", committed, "type", "Committed"));
            data.add(Map.of("sprint", sprintName, "value", completed, "type", "Completed"));
        }

        log.debug("VelocityTrend: analysisId={}, sprints={}", request.getAnalysisId(), itemsBySprint.size());

        return ChartWidgetData.builder()
                .data(data)
                .xField("sprint")
                .yField("value")
                .seriesField("type")
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.VELOCITY_TREND.getFullType())
                .title(SpecificationWidgetType.VELOCITY_TREND.getTitle())
                .description(SpecificationWidgetType.VELOCITY_TREND.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
