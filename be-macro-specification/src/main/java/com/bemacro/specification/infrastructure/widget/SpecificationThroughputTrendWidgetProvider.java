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

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.IsoFields;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Chart widget provider for throughput trend (weekly completed item count).
 * Groups DONE items by the week they were resolved and counts them.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationThroughputTrendWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    public SpecificationThroughputTrendWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.THROUGHPUT_TREND;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Filter to DONE items with a resolvedAt date
        List<SpecificationItem> doneItems = items.stream()
                .filter(item -> "DONE".equalsIgnoreCase(item.getPhase()))
                .filter(item -> item.getResolvedAt() != null)
                .collect(Collectors.toList());

        // Group by year-week using resolvedAt
        Map<String, Long> countByWeek = doneItems.stream()
                .collect(Collectors.groupingBy(
                        item -> {
                            LocalDate date = item.getResolvedAt()
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate();
                            int year = date.get(IsoFields.WEEK_BASED_YEAR);
                            int week = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
                            return String.format("%d-W%02d", year, week);
                        },
                        TreeMap::new,
                        Collectors.counting()
                ));

        List<Map<String, Object>> data = new ArrayList<>();
        for (Map.Entry<String, Long> entry : countByWeek.entrySet()) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("week", entry.getKey());
            point.put("count", entry.getValue());
            data.add(point);
        }

        log.debug("ThroughputTrend: analysisId={}, weeks={}", request.getAnalysisId(), data.size());

        return ChartWidgetData.builder()
                .data(data)
                .xField("week")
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
                .filter(item -> item.getResolvedAt() != null)
                .collect(Collectors.toList());

        return buildDetailTable(items, request, List.of(
                col("key", "Key"), col("title", "Title"), col("type", "Type"),
                col("cycleTimeDays", "Cycle Time (days)"), col("resolvedAt", "Resolved"),
                col("assignee", "Assignee")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("type", item.getType());
            row.put("cycleTimeDays", item.getCycleTimeDays());
            row.put("resolvedAt", item.getResolvedAt());
            row.put("assignee", item.getAssignee());
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.THROUGHPUT_TREND.getFullType())
                .title(SpecificationWidgetType.THROUGHPUT_TREND.getTitle())
                .description(SpecificationWidgetType.THROUGHPUT_TREND.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
