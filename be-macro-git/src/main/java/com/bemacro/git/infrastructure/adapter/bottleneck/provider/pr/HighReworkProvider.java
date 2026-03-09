package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Provider for HIGH_REWORK bottleneck affected items.
 * Shows PRs with high rework ratio (many fixup/rework commits).
 */
@Component
public class HighReworkProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "HIGH_REWORK";
    private static final double DEFAULT_WARNING_THRESHOLD = 30.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 50.0;

    public HighReworkProvider(DevelopmentAnalysisRepository analysisRepository,
                              PullRequestRepository pullRequestRepository,
                              RuleEvaluationService ruleEvaluationService) {
        super(analysisRepository, pullRequestRepository, ruleEvaluationService);
    }

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    protected double getDefaultWarningThreshold() {
        return DEFAULT_WARNING_THRESHOLD;
    }

    @Override
    protected double getDefaultCriticalThreshold() {
        return DEFAULT_CRITICAL_THRESHOLD;
    }

    @Override
    protected List<AffectedItemDto> evaluateAndCollect(List<PullRequest> prs, Thresholds thresholds) {
        return prs.stream()
                .filter(pr -> {
                    double reworkRatio = calculateReworkRatio(pr);
                    return reworkRatio >= thresholds.warning();
                })
                .sorted((a, b) -> Double.compare(calculateReworkRatio(b), calculateReworkRatio(a)))
                .limit(50)
                .map(pr -> toAffectedItem(pr, thresholds))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("commitsCount", "Commits"),
                buildColumnDef("reworkCommits", "Rework Commits"),
                buildColumnDef("reworkRatio", "Rework %")
        );
    }

    private double calculateReworkRatio(PullRequest pr) {
        int totalCommits = pr.getCommitShas() != null ? pr.getCommitShas().size() : 0;
        if (totalCommits == 0) return 0;

        // Each CHANGES_REQUESTED typically leads to another round
        int reworkCommits = Math.max(0, pr.countReviewRounds() - 1);
        return (reworkCommits * 100.0) / totalCommits;
    }

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds) {
        int totalCommits = pr.getCommitShas() != null ? pr.getCommitShas().size() : 0;
        int reworkCommits = Math.max(0, pr.countReviewRounds() - 1);
        double reworkRatio = calculateReworkRatio(pr);
        String severity = reworkRatio >= thresholds.critical() ? "CRITICAL" : "WARNING";

        return buildPrAffectedItem(pr, severity, Map.of(
                "commitsCount", totalCommits,
                "reworkCommits", reworkCommits,
                "reworkRatio", Math.round(reworkRatio * 10) / 10.0
        ));
    }
}
