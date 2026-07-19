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
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

/**
 * Shows the overall DORA performance level as a scorecard.
 * Displays the overall level (Elite/High/Medium/Low) as the current value,
 * with individual metric levels in the description.
 */
@Slf4j
@Component
public class DoraOverviewScorecard extends AbstractDoraWidgetProvider<ScorecardWidgetData> {

    public DoraOverviewScorecard(
            DoraAnalysisRepository doraAnalysisRepository,
            DeploymentRepository deploymentRepository,
            DoraMetricSnapshotRepository snapshotRepository,
            DoraEnvironmentConfigRepository environmentConfigRepository,
            StatisticsCalculator stats) {
        super(doraAnalysisRepository, deploymentRepository, snapshotRepository, environmentConfigRepository, stats);
    }

    @Override
    public WidgetType getType() {
        return DoraWidgetType.DORA_OVERVIEW_SCORECARD;
    }

    @Override
    public ScorecardWidgetData getData(DoraWidgetRequest request) {
        validateRequest(request);

        DoraMetricSnapshot snapshot = getLatestSnapshot(request.getAnalysisId())
                .orElseGet(() -> {
                    log.info("No metric snapshot found for analysis {}", request.getAnalysisId());
                    return null;
                });

        if (snapshot == null) {
            return buildEmptyScorecard();
        }
        String overallLevel = Objects.nonNull(snapshot.getOverallLevel())
                ? snapshot.getOverallLevel().getDisplayName() : "N/A";

        String description = buildDescription(snapshot);

        ComparisonValue comparison = ComparisonValue.builder()
                .current(overallLevel)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix(null)
                .description(description)
                .build();
    }

    private String buildDescription(DoraMetricSnapshot snapshot) {
        String df = Objects.nonNull(snapshot.getDfLevel()) ? snapshot.getDfLevel().getDisplayName() : "N/A";
        String lt = Objects.nonNull(snapshot.getLtLevel()) ? snapshot.getLtLevel().getDisplayName() : "N/A";
        String cfr = Objects.nonNull(snapshot.getCfrLevel()) ? snapshot.getCfrLevel().getDisplayName() : "N/A";
        String fdrt = Objects.nonNull(snapshot.getFdrtLevel()) ? snapshot.getFdrtLevel().getDisplayName() : "N/A";

        return String.format("DF: %s | LT: %s | CFR: %s | FDRT: %s", df, lt, cfr, fdrt);
    }

    private ScorecardWidgetData buildEmptyScorecard() {
        ComparisonValue comparison = ComparisonValue.builder()
                .current("N/A")
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix(null)
                .description("No data available")
                .build();
    }
}
