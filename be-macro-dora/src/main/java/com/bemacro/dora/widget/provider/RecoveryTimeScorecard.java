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

@Slf4j
@Component
public class RecoveryTimeScorecard extends AbstractDoraWidgetProvider<ScorecardWidgetData> {

    public RecoveryTimeScorecard(
            DoraAnalysisRepository doraAnalysisRepository,
            DeploymentRepository deploymentRepository,
            DoraMetricSnapshotRepository snapshotRepository,
            DoraEnvironmentConfigJpaRepository environmentConfigRepository) {
        super(doraAnalysisRepository, deploymentRepository, snapshotRepository, environmentConfigRepository);
    }

    @Override
    public WidgetType getType() {
        return DoraWidgetType.RECOVERY_TIME_SCORECARD;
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
        double currentValue = snapshot.getRecoveryTimeMedianMinutes() != null
                ? snapshot.getRecoveryTimeMedianMinutes() : 0.0;

        String levelDescription = snapshot.getFdrtLevel() != null
                ? snapshot.getFdrtLevel().getDisplayName() : "N/A";

        ComparisonValue comparison = ComparisonValue.builder()
                .current(Math.round(currentValue * 100.0) / 100.0)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix("min")
                .description(levelDescription)
                .build();
    }

    private ScorecardWidgetData buildEmptyScorecard() {
        ComparisonValue comparison = ComparisonValue.builder()
                .current(0.0)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix("min")
                .description("No data available")
                .build();
    }
}
