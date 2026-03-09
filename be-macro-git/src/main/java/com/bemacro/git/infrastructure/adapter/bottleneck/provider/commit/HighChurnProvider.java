package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.service.CommitMetricsCalculator;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Provider for HIGH_CHURN bottleneck affected items.
 * Shows commits with high code churn rate (deleted lines / total lines).
 */
@Component
public class HighChurnProvider extends AbstractCommitRuleProvider {

    private static final String RULE_CODE = "HIGH_CHURN";

    private final CommitMetricsCalculator commitMetricsCalculator;
    private final DevelopmentAnalysisSettingsService settingsService;

    public HighChurnProvider(DevelopmentAnalysisRepository analysisRepository,
                             CommitRepository commitRepository,
                             RuleEvaluationService ruleEvaluationService,
                             CommitMetricsCalculator commitMetricsCalculator,
                             DevelopmentAnalysisSettingsService settingsService) {
        super(analysisRepository, commitRepository, ruleEvaluationService);
        this.commitMetricsCalculator = commitMetricsCalculator;
        this.settingsService = settingsService;
    }

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    protected double getDefaultWarningThreshold() {
        return 50.0;
    }

    @Override
    protected double getDefaultCriticalThreshold() {
        return 70.0;
    }

    @Override
    protected List<AffectedItemDto> evaluateAndCollect(DevelopmentAnalysis analysis, List<Commit> commits, Thresholds thresholds) {
        DevelopmentAnalysisSettingsSnapshot settings = settingsService.getSettings(analysis.getId());
        double thresholdRatio = thresholds.warning() / 100.0;

        return commits.stream()
                .filter(commit -> {
                    var metrics = commitMetricsCalculator.calculate(commit, settings);
                    int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                    if (totalLines == 0) return false;
                    double churnRate = (double) metrics.linesDeleted() / totalLines;
                    return churnRate >= thresholdRatio;
                })
                .sorted((a, b) -> {
                    var metricsA = commitMetricsCalculator.calculate(a, settings);
                    var metricsB = commitMetricsCalculator.calculate(b, settings);
                    int totalA = metricsA.linesAdded() + metricsA.linesDeleted();
                    int totalB = metricsB.linesAdded() + metricsB.linesDeleted();
                    double churnA = totalA > 0 ? (double) metricsA.linesDeleted() / totalA : 0;
                    double churnB = totalB > 0 ? (double) metricsB.linesDeleted() / totalB : 0;
                    return Double.compare(churnB, churnA);
                })
                .limit(50)
                .map(commit -> toAffectedItem(commit, settings, thresholds))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(buildColumnDef("churnRate", "Churn %"));
    }

    private AffectedItemDto toAffectedItem(Commit commit, DevelopmentAnalysisSettingsSnapshot settings, Thresholds thresholds) {
        var metrics = commitMetricsCalculator.calculate(commit, settings);

        int totalLines = metrics.linesAdded() + metrics.linesDeleted();
        double churnRate = totalLines > 0 ? (metrics.linesDeleted() * 100.0) / totalLines : 0;
        String severity = churnRate >= thresholds.critical() ? "CRITICAL" : "WARNING";

        Map<String, Object> ruleMetadata = Map.of(
                "churnRate", Math.round(churnRate * 10) / 10.0
        );

        return buildCommitAffectedItem(commit, severity, ruleMetadata);
    }
}
