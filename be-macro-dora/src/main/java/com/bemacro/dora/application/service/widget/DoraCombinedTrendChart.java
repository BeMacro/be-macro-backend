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
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Combined trend chart showing all four DORA metrics over time.
 * Uses a seriesField to distinguish between the four metric types.
 * Values are normalized to their respective levels (1-4 scale) for comparison.
 */
@Slf4j
@Component
public class DoraCombinedTrendChart extends AbstractDoraWidgetProvider<ChartWidgetData> {

    public DoraCombinedTrendChart(
            DoraAnalysisRepository doraAnalysisRepository,
            DeploymentRepository deploymentRepository,
            DoraMetricSnapshotRepository snapshotRepository,
            DoraEnvironmentConfigRepository environmentConfigRepository,
            StatisticsCalculator stats) {
        super(doraAnalysisRepository, deploymentRepository, snapshotRepository, environmentConfigRepository, stats);
    }

    @Override
    public WidgetType getType() {
        return DoraWidgetType.DORA_COMBINED_TREND;
    }

    @Override
    public ChartWidgetData getData(DoraWidgetRequest request) {
        validateRequest(request);

        DateRange dateRange = getEffectiveDateRange(request, 90);
        Instant start = toStartOfDayUtc(dateRange.getStartDate());
        Instant end = toEndOfDayUtc(dateRange.getEndDate());

        List<DoraMetricSnapshot> snapshots = getSnapshots(request.getAnalysisId(), start, end);
        snapshots.sort(Comparator.comparing(DoraMetricSnapshot::getPeriodStart));

        List<Map<String, Object>> data = new ArrayList<>();

        for (DoraMetricSnapshot snapshot : snapshots) {
            String period = snapshot.getPeriodStart().toString();

            // Deployment Frequency
            addDataPoint(data, period, "Deployment Frequency",
                    snapshot.getDeploymentFrequencyPerDay(),
                    snapshot.getDfLevel() != null ? snapshot.getDfLevel().getRank() : 0);

            // Lead Time
            addDataPoint(data, period, "Lead Time",
                    snapshot.getLeadTimeMedianMinutes(),
                    snapshot.getLtLevel() != null ? snapshot.getLtLevel().getRank() : 0);

            // Change Failure Rate
            addDataPoint(data, period, "Change Failure Rate",
                    snapshot.getChangeFailureRatePercent(),
                    snapshot.getCfrLevel() != null ? snapshot.getCfrLevel().getRank() : 0);

            // Recovery Time
            addDataPoint(data, period, "Recovery Time",
                    snapshot.getRecoveryTimeMedianMinutes(),
                    snapshot.getFdrtLevel() != null ? snapshot.getFdrtLevel().getRank() : 0);
        }

        return ChartWidgetData.builder()
                .data(data)
                .xField("period")
                .yField("levelRank")
                .seriesField("metric")
                .meta(Map.of(
                        "levelRank", Map.of("alias", "Performance Level", "min", 0, "max", 4),
                        "rawValue", Map.of("alias", "Raw Value")))
                .tooltip(Map.of("showMarkers", true))
                .build();
    }

    private void addDataPoint(List<Map<String, Object>> data, String period,
                              String metricName, Double rawValue, int levelRank) {
        Map<String, Object> point = new HashMap<>();
        point.put("period", period);
        point.put("metric", metricName);
        point.put("rawValue", rawValue != null ? Math.round(rawValue * 100.0) / 100.0 : 0.0);
        point.put("levelRank", levelRank);
        data.add(point);
    }
}
