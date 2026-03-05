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

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoField;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Line chart widget showing defect rate trend per week.
 * Groups items by creation week and calculates the defect rate for each period.
 *
 * @author Omer Karabas
 */
@Slf4j
@Component
public class SpecificationDefectTrendWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    public SpecificationDefectTrendWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.DEFECT_TREND;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Group all items by creation week
        Map<String, List<SpecificationItem>> itemsByWeek = items.stream()
                .filter(item -> item.getCreatedAt() != null)
                .collect(Collectors.groupingBy(
                        item -> toWeekKey(item.getCreatedAt()),
                        TreeMap::new,
                        Collectors.toList()
                ));

        List<Map<String, Object>> data = new ArrayList<>();
        for (Map.Entry<String, List<SpecificationItem>> entry : itemsByWeek.entrySet()) {
            String period = entry.getKey();
            List<SpecificationItem> weekItems = entry.getValue();

            long totalCreated = weekItems.size();
            long defectsCreated = weekItems.stream()
                    .filter(SpecificationItem::isDefect)
                    .count();

            double rate = totalCreated > 0
                    ? Math.round((double) defectsCreated / totalCreated * 10000.0) / 100.0
                    : 0.0;

            Map<String, Object> point = new LinkedHashMap<>();
            point.put("period", period);
            point.put("rate", rate);
            point.put("defects", defectsCreated);
            point.put("total", totalCreated);
            data.add(point);
        }

        log.debug("DefectTrend: analysisId={}, periods={}", request.getAnalysisId(), data.size());

        return ChartWidgetData.builder()
                .data(data)
                .xField("period")
                .yField("rate")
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
                .filter(SpecificationItem::isDefect)
                .collect(Collectors.toList());

        return buildDetailTable(items, request, List.of(
                col("key", "Key"), col("title", "Title"), col("type", "Type"),
                col("state", "State"), col("phase", "Phase"),
                col("priority", "Priority"), col("assignee", "Assignee"),
                col("createdAt", "Created")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("type", item.getType());
            row.put("state", item.getState());
            row.put("phase", item.getPhase());
            row.put("priority", item.getPriority());
            row.put("assignee", item.getAssignee());
            row.put("createdAt", item.getCreatedAt());
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.DEFECT_TREND.getFullType())
                .title(SpecificationWidgetType.DEFECT_TREND.getTitle())
                .description(SpecificationWidgetType.DEFECT_TREND.getDescription())
                .visualizationType("CHART")
                .build();
    }

    private String toWeekKey(Instant instant) {
        LocalDate date = instant.atZone(ZoneOffset.UTC).toLocalDate();
        int year = date.getYear();
        int week = date.get(WeekFields.ISO.weekOfWeekBasedYear());
        return String.format("%d-W%02d", year, week);
    }
}
