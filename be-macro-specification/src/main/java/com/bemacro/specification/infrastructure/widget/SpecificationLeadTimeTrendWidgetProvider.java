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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Chart widget provider for lead time trend.
 * Groups DONE items by week (using resolvedAt) and calculates average lead time in hours.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationLeadTimeTrendWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    private static final DateTimeFormatter WEEK_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public SpecificationLeadTimeTrendWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.LEAD_TIME_TREND;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Filter to DONE items with resolvedAt and leadTimeDays
        List<SpecificationItem> doneItems = items.stream()
                .filter(item -> "DONE".equalsIgnoreCase(item.getPhase()))
                .filter(item -> item.getResolvedAt() != null)
                .filter(item -> item.getLeadTimeDays() != null)
                .toList();

        // Group by week (Monday of the week based on resolvedAt)
        Map<LocalDate, List<SpecificationItem>> itemsByWeek = doneItems.stream()
                .collect(Collectors.groupingBy(
                        item -> item.getResolvedAt()
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                        TreeMap::new,
                        Collectors.toList()
                ));

        // Calculate average lead time in hours per week
        List<Map<String, Object>> data = new ArrayList<>();
        for (Map.Entry<LocalDate, List<SpecificationItem>> entry : itemsByWeek.entrySet()) {
            LocalDate weekStart = entry.getKey();
            List<SpecificationItem> weekItems = entry.getValue();

            double avgLeadTimeHours = weekItems.stream()
                    .mapToDouble(item -> item.getLeadTimeDays() * 24.0)
                    .average()
                    .orElse(0.0);

            data.add(Map.of(
                    "date", weekStart.format(WEEK_FORMATTER),
                    "value", Math.round(avgLeadTimeHours * 100.0) / 100.0
            ));
        }

        log.debug("LeadTimeTrend: analysisId={}, weeks={}, doneItems={}",
                request.getAnalysisId(), data.size(), doneItems.size());

        return ChartWidgetData.builder()
                .data(data)
                .xField("date")
                .yField("value")
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.LEAD_TIME_TREND.getFullType())
                .title(SpecificationWidgetType.LEAD_TIME_TREND.getTitle())
                .description(SpecificationWidgetType.LEAD_TIME_TREND.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
