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
 * Provider for LARGE_COMMITS bottleneck affected items.
 * Shows commits that exceed the configured line threshold.
 */
@Component
public class LargeCommitsProvider extends AbstractCommitRuleProvider {

    private static final String RULE_CODE = "LARGE_COMMITS";

    private final CommitMetricsCalculator commitMetricsCalculator;
    private final DevelopmentAnalysisSettingsService settingsService;

    public LargeCommitsProvider(DevelopmentAnalysisRepository analysisRepository,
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
        return 300.0;
    }

    @Override
    protected double getDefaultCriticalThreshold() {
        return 500.0;
    }

    @Override
    protected List<AffectedItemDto> evaluateAndCollect(DevelopmentAnalysis analysis, List<Commit> commits, Thresholds thresholds) {
        DevelopmentAnalysisSettingsSnapshot settings = settingsService.getSettings(analysis.getId());

        return commits.stream()
                .filter(commit -> {
                    var metrics = commitMetricsCalculator.calculate(commit, settings);
                    int totalLines = metrics.linesAdded() + metrics.linesDeleted();
                    return totalLines >= thresholds.warning();
                })
                .sorted((a, b) -> {
                    var metricsA = commitMetricsCalculator.calculate(a, settings);
                    var metricsB = commitMetricsCalculator.calculate(b, settings);
                    int totalA = metricsA.linesAdded() + metricsA.linesDeleted();
                    int totalB = metricsB.linesAdded() + metricsB.linesDeleted();
                    return Integer.compare(totalB, totalA);
                })
                .limit(50)
                .map(commit -> toAffectedItem(commit, settings, thresholds))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("linesAdded", "Added"),
                buildColumnDef("linesDeleted", "Deleted"),
                buildColumnDef("linesEdited", "Edited"),
                buildColumnDef("netLines", "Net"),
                buildColumnDef("totalChanges", "Total")
        );
    }

    private AffectedItemDto toAffectedItem(Commit commit, DevelopmentAnalysisSettingsSnapshot settings, Thresholds thresholds) {
        var metrics = commitMetricsCalculator.calculate(commit, settings);

        int totalLines = metrics.linesAdded() + metrics.linesDeleted();
        String severity = totalLines >= thresholds.critical() ? "CRITICAL" : "WARNING";

        Map<String, Object> ruleMetadata = Map.of(
                "linesAdded", metrics.linesAdded(),
                "linesDeleted", metrics.linesDeleted(),
                "linesEdited", metrics.linesEdited(),
                "netLines", metrics.linesAdded() - metrics.linesDeleted(),
                "totalChanges", metrics.linesAdded() + metrics.linesDeleted() + metrics.linesEdited()
        );

        return buildCommitAffectedItem(commit, severity, ruleMetadata);
    }
}
