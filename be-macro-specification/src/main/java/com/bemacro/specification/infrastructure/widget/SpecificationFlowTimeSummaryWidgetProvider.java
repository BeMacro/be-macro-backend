package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Scorecard widget that summarizes flow time metrics for completed items.
 * Displays average lead time, cycle time, and reaction time in hours.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationFlowTimeSummaryWidgetProvider extends AbstractSpecificationWidgetProvider<ScorecardWidgetData> {

    private static final String DONE_PHASE = "DONE";
    private static final double HOURS_PER_DAY = 24.0;

    public SpecificationFlowTimeSummaryWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.FLOW_TIME_SUMMARY;
    }

    @Override
    public ScorecardWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        List<SpecificationItem> doneItems = items.stream()
                .filter(item -> DONE_PHASE.equalsIgnoreCase(item.getPhase()))
                .collect(Collectors.toList());

        if (doneItems.isEmpty()) {
            return buildEmptyResult();
        }

        List<Double> leadTimes = doneItems.stream()
                .map(SpecificationItem::getLeadTimeDays)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        List<Double> cycleTimes = doneItems.stream()
                .map(SpecificationItem::getCycleTimeDays)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        List<Double> reactionTimes = doneItems.stream()
                .map(SpecificationItem::getReactionTimeDays)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        double avgLeadTimeDays = stats.calculateMean(leadTimes);
        double avgCycleTimeDays = stats.calculateMean(cycleTimes);
        double avgReactionTimeDays = stats.calculateMean(reactionTimes);

        double avgLeadTimeHours = Math.round(avgLeadTimeDays * HOURS_PER_DAY * 10.0) / 10.0;
        double avgCycleTimeHours = Math.round(avgCycleTimeDays * HOURS_PER_DAY * 10.0) / 10.0;
        double avgReactionTimeHours = Math.round(avgReactionTimeDays * HOURS_PER_DAY * 10.0) / 10.0;

        double medianLeadTimeDays = stats.calculateMedian(leadTimes);
        double medianCycleTimeDays = stats.calculateMedian(cycleTimes);
        double medianReactionTimeDays = stats.calculateMedian(reactionTimes);

        log.debug("FlowTimeSummary: analysisId={}, doneItems={}, avgLead={}h, avgCycle={}h, avgReaction={}h",
                request.getAnalysisId(), doneItems.size(), avgLeadTimeHours, avgCycleTimeHours, avgReactionTimeHours);

        ComparisonValue value = ComparisonValue.builder()
                .current(avgLeadTimeHours)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        String description = String.format("Lead Time: %.1fh, Cycle Time: %.1fh, Reaction Time: %.1fh",
                avgLeadTimeHours, avgCycleTimeHours, avgReactionTimeHours);

        return ScorecardWidgetData.builder()
                .value(value)
                .suffix("h")
                .description(description)
                .build();
    }

    private ScorecardWidgetData buildEmptyResult() {
        ComparisonValue value = ComparisonValue.builder()
                .current(0.0)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(value)
                .suffix("h")
                .description("Lead Time: 0.0h, Cycle Time: 0.0h, Reaction Time: 0.0h")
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
                .toList();

        return buildDetailTable(items, request, List.of(
                col("key", "Key"), col("title", "Title"), col("state", "State"),
                col("leadTimeDays", "Lead Time (days)"), col("cycleTimeDays", "Cycle Time (days)"),
                col("reactionTimeDays", "Reaction Time (days)"), col("assignee", "Assignee")
        ), item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", item.getKey());
            row.put("title", item.getTitle());
            row.put("state", item.getState());
            row.put("leadTimeDays", item.getLeadTimeDays());
            row.put("cycleTimeDays", item.getCycleTimeDays());
            row.put("reactionTimeDays", item.getReactionTimeDays());
            row.put("assignee", item.getAssignee());
            row.put("webUrl", item.getWebUrl());
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.FLOW_TIME_SUMMARY.getFullType())
                .title(SpecificationWidgetType.FLOW_TIME_SUMMARY.getTitle())
                .description(SpecificationWidgetType.FLOW_TIME_SUMMARY.getDescription())
                .visualizationType("METRIC")
                .build();
    }
}
