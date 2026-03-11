package com.bemacro.dora.widget.provider;

import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraEnvironmentConfigJpaRepository;
import com.bemacro.dora.widget.AbstractDoraWidgetProvider;
import com.bemacro.dora.widget.DoraWidgetRequest;
import com.bemacro.dora.widget.DoraWidgetType;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import org.springframework.stereotype.Component;

@Component
public class ChangeFailureRateScorecard extends AbstractDoraWidgetProvider<ScorecardWidgetData> {

    public ChangeFailureRateScorecard(
            DoraAnalysisRepository doraAnalysisRepository,
            DeploymentRepository deploymentRepository,
            DoraMetricSnapshotRepository snapshotRepository,
            DoraEnvironmentConfigJpaRepository environmentConfigRepository) {
        super(doraAnalysisRepository, deploymentRepository, snapshotRepository, environmentConfigRepository);
    }

    @Override
    public WidgetType getType() {
        return DoraWidgetType.CHANGE_FAILURE_RATE_SCORECARD;
    }

    @Override
    public ScorecardWidgetData getData(DoraWidgetRequest request) {
        validateRequest(request);
        return buildMetricScorecard(
                request.getAnalysisId(),
                DoraMetricSnapshot::getChangeFailureRatePercent,
                DoraMetricSnapshot::getCfrLevel,
                "%");
    }
}
