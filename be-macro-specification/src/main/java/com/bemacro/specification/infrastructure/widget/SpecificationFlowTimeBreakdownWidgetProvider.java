package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Chart widget that breaks down flow time by sub-phase.
 * Parses timeInSubPhasesJson from completed items and calculates
 * the average time spent in each sub-phase.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationFlowTimeBreakdownWidgetProvider extends AbstractSpecificationWidgetProvider<ChartWidgetData> {

    private static final String DONE_PHASE = "DONE";
    private static final TypeReference<Map<String, Double>> SUB_PHASE_TYPE_REF = new TypeReference<>() {};

    private final ObjectMapper objectMapper;

    public SpecificationFlowTimeBreakdownWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository,
            ObjectMapper objectMapper) {
        super(itemRepository, analysisRepository);
        this.objectMapper = objectMapper;
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.FLOW_TIME_BREAKDOWN;
    }

    @Override
    public ChartWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        List<SpecificationItem> doneItems = items.stream()
                .filter(item -> DONE_PHASE.equalsIgnoreCase(item.getPhase()))
                .filter(item -> item.getTimeInSubPhasesJson() != null && !item.getTimeInSubPhasesJson().isBlank())
                .collect(Collectors.toList());

        // Accumulate sub-phase totals and counts
        Map<String, Double> subPhaseTotals = new LinkedHashMap<>();
        Map<String, Integer> subPhaseCounts = new LinkedHashMap<>();

        for (SpecificationItem item : doneItems) {
            try {
                Map<String, Double> subPhases = objectMapper.readValue(item.getTimeInSubPhasesJson(), SUB_PHASE_TYPE_REF);
                if (subPhases != null) {
                    subPhases.forEach((subPhase, days) -> {
                        if (days != null) {
                            subPhaseTotals.merge(subPhase, days, Double::sum);
                            subPhaseCounts.merge(subPhase, 1, Integer::sum);
                        }
                    });
                }
            } catch (Exception e) {
                log.warn("Failed to parse timeInSubPhasesJson for item {}: {}", item.getKey(), e.getMessage());
            }
        }

        // Calculate averages and build chart data
        List<Map<String, Object>> data = new ArrayList<>();
        subPhaseTotals.forEach((subPhase, total) -> {
            int count = subPhaseCounts.getOrDefault(subPhase, 1);
            double avgDays = Math.round((total / count) * 100.0) / 100.0;

            Map<String, Object> point = new LinkedHashMap<>();
            point.put("subPhase", subPhase);
            point.put("avgDays", avgDays);
            data.add(point);
        });

        // Sort by avgDays descending for better visualization
        data.sort((a, b) -> Double.compare(
                ((Number) b.get("avgDays")).doubleValue(),
                ((Number) a.get("avgDays")).doubleValue()
        ));

        log.debug("FlowTimeBreakdown: analysisId={}, doneItems={}, subPhases={}",
                request.getAnalysisId(), doneItems.size(), data.size());

        return ChartWidgetData.builder()
                .data(data)
                .xField("subPhase")
                .yField("avgDays")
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
                .filter(item -> DONE_PHASE.equalsIgnoreCase(item.getPhase()))
                .collect(Collectors.toList());

        return buildDetailTable(items, request, List.of(
                col("key", "Key"), col("title", "Title"),
                col("cycleTimeDays", "Cycle Time (days)"), col("leadTimeDays", "Lead Time (days)"),
                col("timeInBacklogDays", "Backlog (days)"), col("timeInProgressDays", "In Progress (days)"),
                col("assignee", "Assignee")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("cycleTimeDays", item.getCycleTimeDays());
            row.put("leadTimeDays", item.getLeadTimeDays());
            row.put("timeInBacklogDays", item.getTimeInBacklogDays());
            row.put("timeInProgressDays", item.getTimeInProgressDays());
            row.put("assignee", item.getAssignee());
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.FLOW_TIME_BREAKDOWN.getFullType())
                .title(SpecificationWidgetType.FLOW_TIME_BREAKDOWN.getTitle())
                .description(SpecificationWidgetType.FLOW_TIME_BREAKDOWN.getDescription())
                .visualizationType("CHART")
                .build();
    }
}
