package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoField;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Multi-series line chart widget showing lead time, cycle time, and reaction time
 * trends over weekly periods for completed items.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationFlowTimeTrendWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    private static final String DONE_PHASE = "DONE";
    private static final int DEFAULT_DAYS = 90;

    private static final String METRIC_LEAD_TIME = "Lead Time";
    private static final String METRIC_CYCLE_TIME = "Cycle Time";
    private static final String METRIC_REACTION_TIME = "Reaction Time";

    public SpecificationFlowTimeTrendWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.FLOW_TIME_TREND;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        DateRange dateRange = getEffectiveDateRange(request, DEFAULT_DAYS);
        List<SpecificationItem> items = fetchItemsWithFilters(request);

        // Filter to DONE items with resolvedAt within the date range
        List<SpecificationItem> doneItems = items.stream()
                .filter(item -> DONE_PHASE.equalsIgnoreCase(item.getPhase()))
                .filter(item -> item.getResolvedAt() != null)
                .filter(item -> {
                    if (dateRange == null) return true;
                    LocalDate resolvedDate = item.getResolvedAt().atZone(ZoneOffset.UTC).toLocalDate();
                    return !resolvedDate.isBefore(dateRange.getStartDate()) && !resolvedDate.isAfter(dateRange.getEndDate());
                })
                .collect(Collectors.toList());

        // Group by week (using the Monday of each week)
        Map<LocalDate, List<SpecificationItem>> weeklyGroups = doneItems.stream()
                .collect(Collectors.groupingBy(
                        item -> {
                            LocalDate resolvedDate = item.getResolvedAt().atZone(ZoneOffset.UTC).toLocalDate();
                            return resolvedDate.with(ChronoField.DAY_OF_WEEK, 1); // Monday
                        },
                        TreeMap::new,
                        Collectors.toList()
                ));

        // Build multi-series data
        List<Map<String, Object>> data = new ArrayList<>();

        weeklyGroups.forEach((weekStart, weekItems) -> {
            String dateStr = weekStart.toString();

            List<Double> leadTimes = weekItems.stream()
                    .map(SpecificationItem::getLeadTimeDays)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            List<Double> cycleTimes = weekItems.stream()
                    .map(SpecificationItem::getCycleTimeDays)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            List<Double> reactionTimes = weekItems.stream()
                    .map(SpecificationItem::getReactionTimeDays)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            double avgLeadTime = stats.calculateMean(leadTimes);
            double avgCycleTime = stats.calculateMean(cycleTimes);
            double avgReactionTime = stats.calculateMean(reactionTimes);

            // Lead Time series point
            Map<String, Object> leadPoint = new HashMap<>();
            leadPoint.put("date", dateStr);
            leadPoint.put("value", Math.round(avgLeadTime * 100.0) / 100.0);
            leadPoint.put("metric", METRIC_LEAD_TIME);
            data.add(leadPoint);

            // Cycle Time series point
            Map<String, Object> cyclePoint = new HashMap<>();
            cyclePoint.put("date", dateStr);
            cyclePoint.put("value", Math.round(avgCycleTime * 100.0) / 100.0);
            cyclePoint.put("metric", METRIC_CYCLE_TIME);
            data.add(cyclePoint);

            // Reaction Time series point
            Map<String, Object> reactionPoint = new HashMap<>();
            reactionPoint.put("date", dateStr);
            reactionPoint.put("value", Math.round(avgReactionTime * 100.0) / 100.0);
            reactionPoint.put("metric", METRIC_REACTION_TIME);
            data.add(reactionPoint);
        });

        log.debug("FlowTimeTrend: analysisId={}, doneItems={}, weeks={}",
                request.getAnalysisId(), doneItems.size(), weeklyGroups.size());

        return ChartWidgetData.builder()
                .data(data)
                .xField("date")
                .yField("value")
                .seriesField("metric")
                .meta(Map.of("value", Map.of("alias", "Days")))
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
                col("key", "Key"), col("title", "Title"),
                col("leadTimeDays", "Lead Time (days)"), col("cycleTimeDays", "Cycle Time (days)"),
                col("reactionTimeDays", "Reaction Time (days)"), col("assignee", "Assignee"),
                col("resolvedAt", "Resolved")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("leadTimeDays", item.getLeadTimeDays());
            row.put("cycleTimeDays", item.getCycleTimeDays());
            row.put("reactionTimeDays", item.getReactionTimeDays());
            row.put("assignee", item.getAssignee());
            row.put("resolvedAt", item.getResolvedAt());
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.FLOW_TIME_TREND.getFullType())
                .title(SpecificationWidgetType.FLOW_TIME_TREND.getTitle())
                .description(SpecificationWidgetType.FLOW_TIME_TREND.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
