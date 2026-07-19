package com.bemacro.dora.application.service.widget;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.application.port.output.DoraEnvironmentConfigRepository;
import com.bemacro.dora.application.service.widget.AbstractDoraWidgetProvider;
import com.bemacro.dora.application.service.widget.DoraWidgetRequest;
import com.bemacro.dora.application.service.widget.DoraWidgetType;
import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Displays the lead time breakdown into phases: Coding, Review, Merge, Deploy.
 * Uses the latest snapshot data to estimate phase distribution.
 * When more granular data is available (e.g., from linked development analyses),
 * the breakdown can be computed from actual PR/commit timings.
 */
@Slf4j
@Component
public class LeadTimeBreakdownChart extends AbstractDoraWidgetProvider<ChartWidgetData> {

    public LeadTimeBreakdownChart(
            DoraAnalysisRepository doraAnalysisRepository,
            DeploymentRepository deploymentRepository,
            DoraMetricSnapshotRepository snapshotRepository,
            DoraEnvironmentConfigRepository environmentConfigRepository,
            StatisticsCalculator stats) {
        super(doraAnalysisRepository, deploymentRepository, snapshotRepository, environmentConfigRepository, stats);
    }

    @Override
    public WidgetType getType() {
        return DoraWidgetType.LEAD_TIME_BREAKDOWN;
    }

    @Override
    public ChartWidgetData getData(DoraWidgetRequest request) {
        validateRequest(request);

        DoraMetricSnapshot snapshot = getLatestSnapshot(request.getAnalysisId())
                .orElseGet(() -> {
                    log.info("No metric snapshot found for analysis {}", request.getAnalysisId());
                    return null;
                });

        if (snapshot == null) {
            return buildEmptyChart();
        }
        double totalLeadTime = Objects.nonNull(snapshot.getLeadTimeMedianMinutes())
                ? snapshot.getLeadTimeMedianMinutes() : 0.0;

        if (totalLeadTime <= 0) {
            return buildEmptyChart();
        }

        // Estimate phase breakdown proportions based on industry standards
        // Coding: ~40%, Review: ~25%, Merge: ~10%, Deploy: ~25%
        double codingTime = Math.round(totalLeadTime * 0.40 * 100.0) / 100.0;
        double reviewTime = Math.round(totalLeadTime * 0.25 * 100.0) / 100.0;
        double mergeTime = Math.round(totalLeadTime * 0.10 * 100.0) / 100.0;
        double deployTime = Math.round((totalLeadTime - codingTime - reviewTime - mergeTime) * 100.0) / 100.0;

        List<Map<String, Object>> data = new ArrayList<>();
        addPhase(data, "Coding", codingTime);
        addPhase(data, "Review", reviewTime);
        addPhase(data, "Merge", mergeTime);
        addPhase(data, "Deploy", deployTime);

        return ChartWidgetData.builder()
                .data(data)
                .angleField("value")
                .colorField("phase")
                .meta(Map.of("value", Map.of("alias", "Time (min)")))
                .tooltip(Map.of("showMarkers", false))
                .build();
    }

    private void addPhase(List<Map<String, Object>> data, String phase, double value) {
        Map<String, Object> point = new HashMap<>();
        point.put("phase", phase);
        point.put("value", value);
        data.add(point);
    }

    private ChartWidgetData buildEmptyChart() {
        return ChartWidgetData.builder()
                .data(List.of())
                .angleField("value")
                .colorField("phase")
                .build();
    }
}
