package com.bemacro.dora.widget.provider;

import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraEnvironmentConfigJpaRepository;
import com.bemacro.dora.widget.AbstractDoraWidgetProvider;
import com.bemacro.dora.widget.DoraWidgetRequest;
import com.bemacro.dora.widget.DoraWidgetType;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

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
            DoraEnvironmentConfigJpaRepository environmentConfigRepository) {
        super(doraAnalysisRepository, deploymentRepository, snapshotRepository, environmentConfigRepository);
    }

    @Override
    public WidgetType getType() {
        return DoraWidgetType.DORA_OVERVIEW_SCORECARD;
    }

    @Override
    public ScorecardWidgetData getData(DoraWidgetRequest request) {
        validateRequest(request);

        Optional<DoraMetricSnapshot> latestOpt = getLatestSnapshot(request.getAnalysisId());
        if (latestOpt.isEmpty()) {
            log.info("No metric snapshot found for analysis {}", request.getAnalysisId());
            return buildEmptyScorecard();
        }

        DoraMetricSnapshot snapshot = latestOpt.get();
        String overallLevel = snapshot.getOverallLevel() != null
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
        String df = snapshot.getDfLevel() != null ? snapshot.getDfLevel().getDisplayName() : "N/A";
        String lt = snapshot.getLtLevel() != null ? snapshot.getLtLevel().getDisplayName() : "N/A";
        String cfr = snapshot.getCfrLevel() != null ? snapshot.getCfrLevel().getDisplayName() : "N/A";
        String fdrt = snapshot.getFdrtLevel() != null ? snapshot.getFdrtLevel().getDisplayName() : "N/A";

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
