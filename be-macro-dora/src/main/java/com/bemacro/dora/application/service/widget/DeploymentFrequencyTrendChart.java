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

@Slf4j
@Component
public class DeploymentFrequencyTrendChart extends AbstractDoraWidgetProvider<ChartWidgetData> {

    public DeploymentFrequencyTrendChart(
            DoraAnalysisRepository doraAnalysisRepository,
            DeploymentRepository deploymentRepository,
            DoraMetricSnapshotRepository snapshotRepository,
            DoraEnvironmentConfigRepository environmentConfigRepository,
            StatisticsCalculator stats) {
        super(doraAnalysisRepository, deploymentRepository, snapshotRepository, environmentConfigRepository, stats);
    }

    @Override
    public WidgetType getType() {
        return DoraWidgetType.DEPLOYMENT_FREQUENCY_TREND;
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
            Map<String, Object> point = new HashMap<>();
            point.put("period", snapshot.getPeriodStart().toString());
            double value = snapshot.getDeploymentFrequencyPerDay() != null
                    ? snapshot.getDeploymentFrequencyPerDay() : 0.0;
            point.put("value", Math.round(value * 100.0) / 100.0);
            point.put("level", snapshot.getDfLevel() != null ? snapshot.getDfLevel().getDisplayName() : "N/A");
            data.add(point);
        }

        return ChartWidgetData.builder()
                .data(data)
                .xField("period")
                .yField("value")
                .meta(Map.of("value", Map.of("alias", "Deploys/Day")))
                .tooltip(Map.of("showMarkers", true))
                .build();
    }
}
