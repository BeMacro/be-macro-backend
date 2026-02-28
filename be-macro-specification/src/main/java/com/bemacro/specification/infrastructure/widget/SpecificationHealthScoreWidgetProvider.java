package com.bemacro.specification.infrastructure.widget;

import com.bemacro.specification.domain.entity.PhaseConfig;
import com.bemacro.specification.domain.entity.SpecificationAnalysis;
import com.bemacro.specification.domain.entity.SpecificationItem;
import com.bemacro.specification.infrastructure.repository.SpecificationAnalysisRepository;
import com.bemacro.specification.infrastructure.repository.SpecificationItemRepository;
import com.bemacro.specification.presentation.request.SpecificationWidgetRequest;
import com.bemacro.widget.domain.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.response.ComparisonValue;
import com.bemacro.widget.model.response.ScorecardWidgetData;
import com.bemacro.widget.model.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Scorecard widget that calculates an overall board health score (0-100)
 * based on a weighted average of five key indicators:
 * Flow Efficiency, WIP Compliance, Defect Rate, First Time Pass, and Blocker-Free.
 *
 * @author Ömer Karabaş
 */
@Slf4j
@Component
public class SpecificationHealthScoreWidgetProvider extends AbstractSpecificationWidgetProvider<ScorecardWidgetData> {

    private static final String DONE_PHASE = "DONE";
    private static final String IN_PROGRESS_PHASE = "IN_PROGRESS";

    private static final double WEIGHT_FLOW_EFFICIENCY = 0.25;
    private static final double WEIGHT_WIP_COMPLIANCE = 0.20;
    private static final double WEIGHT_DEFECT_RATE = 0.20;
    private static final double WEIGHT_FIRST_TIME_PASS = 0.20;
    private static final double WEIGHT_BLOCKER_FREE = 0.15;

    public SpecificationHealthScoreWidgetProvider(
            SpecificationItemRepository itemRepository,
            SpecificationAnalysisRepository analysisRepository) {
        super(itemRepository, analysisRepository);
    }

    @Override
    public WidgetType getType() {
        return SpecificationWidgetType.HEALTH_SCORE;
    }

    @Override
    public ScorecardWidgetData getData(SpecificationWidgetRequest request) {
        validateRequest(request);

        List<SpecificationItem> items = fetchItemsWithFilters(request);

        if (items.isEmpty()) {
            return buildEmptyResult();
        }

        SpecificationAnalysis analysis = getAnalysis(request.getAnalysisId());

        int total = items.size();

        List<SpecificationItem> doneItems = items.stream()
                .filter(item -> DONE_PHASE.equalsIgnoreCase(item.getPhase()))
                .collect(Collectors.toList());

        long inProgressCount = items.stream()
                .filter(item -> IN_PROGRESS_PHASE.equalsIgnoreCase(item.getPhase()))
                .count();

        long defectCount = items.stream()
                .filter(SpecificationItem::isDefect)
                .count();

        // 1. Flow Efficiency: ratio of active work time to total lead time
        double flowEfficiencyScore = calculateFlowEfficiency(doneItems);

        // 2. WIP Compliance: penalize if too many items are in progress
        double wipComplianceScore = calculateWipCompliance(inProgressCount, total);

        // 3. Defect Rate: lower defect ratio is better
        double defectRateScore = (1.0 - (double) defectCount / total) * 100.0;

        // 4. First Time Pass: items completed without regressions
        double firstTimePassScore = calculateFirstTimePass(doneItems);

        // 5. Blocker-Free: items not in wait statuses
        double blockerFreeScore = calculateBlockerFree(items, analysis);

        // Weighted average
        double healthScore = (flowEfficiencyScore * WEIGHT_FLOW_EFFICIENCY)
                + (wipComplianceScore * WEIGHT_WIP_COMPLIANCE)
                + (defectRateScore * WEIGHT_DEFECT_RATE)
                + (firstTimePassScore * WEIGHT_FIRST_TIME_PASS)
                + (blockerFreeScore * WEIGHT_BLOCKER_FREE);

        healthScore = Math.round(healthScore * 10.0) / 10.0;
        healthScore = Math.max(0, Math.min(100, healthScore));

        log.debug("HealthScore: analysisId={}, score={}, flowEff={}, wipComp={}, defectRate={}, ftp={}, blockerFree={}",
                request.getAnalysisId(), healthScore,
                Math.round(flowEfficiencyScore), Math.round(wipComplianceScore),
                Math.round(defectRateScore), Math.round(firstTimePassScore), Math.round(blockerFreeScore));

        ComparisonValue value = ComparisonValue.builder()
                .current(healthScore)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(value)
                .description("Health Score: " + (int) healthScore + "/100")
                .build();
    }

    private double calculateFlowEfficiency(List<SpecificationItem> doneItems) {
        if (doneItems.isEmpty()) {
            return 0.0;
        }

        List<Double> leadTimes = doneItems.stream()
                .map(SpecificationItem::getLeadTimeDays)
                .filter(Objects::nonNull)
                .filter(v -> v > 0)
                .collect(Collectors.toList());

        List<Double> cycleTimes = doneItems.stream()
                .map(SpecificationItem::getCycleTimeDays)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        double avgLeadTimeDays = stats.calculateMean(leadTimes);
        double avgCycleTimeDays = stats.calculateMean(cycleTimes);

        if (avgLeadTimeDays <= 0) {
            return 0.0;
        }

        return Math.min(100.0, (avgCycleTimeDays / avgLeadTimeDays) * 100.0);
    }

    private double calculateWipCompliance(long inProgressCount, int total) {
        double threshold = total * 0.3;
        if (inProgressCount < threshold) {
            return 100.0;
        }
        double excess = inProgressCount - threshold;
        return Math.max(0, 100.0 - excess * 10.0);
    }

    private double calculateFirstTimePass(List<SpecificationItem> doneItems) {
        if (doneItems.isEmpty()) {
            return 100.0;
        }

        long firstTimePassCount = doneItems.stream()
                .filter(item -> item.getRegressionCount() == null || item.getRegressionCount() == 0)
                .count();

        return ((double) firstTimePassCount / doneItems.size()) * 100.0;
    }

    private double calculateBlockerFree(List<SpecificationItem> items, SpecificationAnalysis analysis) {
        // Collect all wait statuses from phase configuration
        Set<String> waitStatuses = new HashSet<>();
        if (analysis.getPhases() != null) {
            for (PhaseConfig phase : analysis.getPhases()) {
                if (phase.getWaitStatuses() != null) {
                    phase.getWaitStatuses().stream()
                            .map(String::toLowerCase)
                            .forEach(waitStatuses::add);
                }
            }
        }

        if (waitStatuses.isEmpty()) {
            return 100.0;
        }

        long blockedCount = items.stream()
                .filter(item -> item.getState() != null && waitStatuses.contains(item.getState().toLowerCase()))
                .count();

        return ((double) (items.size() - blockedCount) / items.size()) * 100.0;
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
                .description("Health Score: 0/100")
                .build();
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(SpecificationWidgetRequest request) {
        validateRequest(request);
        List<SpecificationItem> items = fetchItemsWithFilters(request);

        return buildDetailTable(items, request, List.of(
                col("key", "Key"), col("title", "Title"), col("phase", "Phase"),
                col("state", "State"), col("cycleTimeDays", "Cycle Time (days)"),
                col("leadTimeDays", "Lead Time (days)"), col("regressionCount", "Regressions"),
                col("isDefect", "Defect")
        ), item -> {
            Map<String, Object> row = itemToRow(item);
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(SpecificationWidgetType.HEALTH_SCORE.getFullType())
                .title(SpecificationWidgetType.HEALTH_SCORE.getTitle())
                .description(SpecificationWidgetType.HEALTH_SCORE.getDescription())
                .visualizationType("METRIC")
                .build();
    }
}
