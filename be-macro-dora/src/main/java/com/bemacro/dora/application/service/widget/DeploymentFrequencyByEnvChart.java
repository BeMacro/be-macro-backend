package com.bemacro.dora.application.service.widget;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.dora.domain.entity.Deployment;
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
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Shows deployment frequency grouped by environment.
 * Each bar/segment represents an environment with its deployment count
 * and calculated frequency (deploys/day).
 */
@Slf4j
@Component
public class DeploymentFrequencyByEnvChart extends AbstractDoraWidgetProvider<ChartWidgetData> {

    public DeploymentFrequencyByEnvChart(
            DoraAnalysisRepository doraAnalysisRepository,
            DeploymentRepository deploymentRepository,
            DoraMetricSnapshotRepository snapshotRepository,
            DoraEnvironmentConfigRepository environmentConfigRepository,
            StatisticsCalculator stats) {
        super(doraAnalysisRepository, deploymentRepository, snapshotRepository, environmentConfigRepository, stats);
    }

    @Override
    public WidgetType getType() {
        return DoraWidgetType.DF_BY_ENVIRONMENT;
    }

    @Override
    public ChartWidgetData getData(DoraWidgetRequest request) {
        validateRequest(request);

        DateRange dateRange = getEffectiveDateRange(request, 30);
        Instant start = toStartOfDayUtc(dateRange.getStartDate());
        Instant end = toEndOfDayUtc(dateRange.getEndDate());

        // Get all deployments (not just production) to show per-environment view
        List<Deployment> allDeployments = getAllDeployments(request.getAnalysisId(), start, end);

        if (allDeployments.isEmpty()) {
            log.info("No deployments found for analysis {} in the given date range", request.getAnalysisId());
            return buildEmptyChart();
        }

        long daysBetween = ChronoUnit.DAYS.between(
                dateRange.getStartDate(), dateRange.getEndDate());
        double days = Math.max(daysBetween, 1);

        // Group by environment
        Map<String, List<Deployment>> byEnv = allDeployments.stream()
                .filter(d -> Objects.nonNull(d.getEnvironment()))
                .collect(Collectors.groupingBy(Deployment::getEnvironment));

        List<Map<String, Object>> data = new ArrayList<>();
        for (Map.Entry<String, List<Deployment>> entry : byEnv.entrySet()) {
            String env = entry.getKey();
            int count = entry.getValue().size();
            double frequency = Math.round((count / days) * 100.0) / 100.0;

            long successful = entry.getValue().stream()
                    .filter(d -> Objects.nonNull(d.getStatus()) && d.getStatus().isSuccessful())
                    .count();
            long failed = entry.getValue().stream()
                    .filter(d -> Objects.nonNull(d.getStatus()) && d.getStatus().isFailed())
                    .count();

            Map<String, Object> point = new HashMap<>();
            point.put("environment", env);
            point.put("count", count);
            point.put("frequency", frequency);
            point.put("successful", successful);
            point.put("failed", failed);
            data.add(point);
        }

        // Sort by count descending
        data.sort((a, b) -> Integer.compare((int) b.get("count"), (int) a.get("count")));

        return ChartWidgetData.builder()
                .data(data)
                .xField("environment")
                .yField("count")
                .meta(Map.of(
                        "count", Map.of("alias", "Deployments"),
                        "frequency", Map.of("alias", "Deploys/Day")))
                .tooltip(Map.of("showMarkers", false))
                .build();
    }

    private ChartWidgetData buildEmptyChart() {
        return ChartWidgetData.builder()
                .data(List.of())
                .xField("environment")
                .yField("count")
                .build();
    }
}
