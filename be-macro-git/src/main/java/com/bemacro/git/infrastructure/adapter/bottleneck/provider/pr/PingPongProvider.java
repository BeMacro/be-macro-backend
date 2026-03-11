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
 * Provider for PING_PONG bottleneck affected items.
 * Shows PRs with too many review cycles (back and forth).
 */
@Component
public class PingPongProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "PING_PONG";
    private static final double DEFAULT_WARNING_THRESHOLD = 3.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 5.0;

    public PingPongProvider(DevelopmentAnalysisRepository analysisRepository,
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
                    int reviewCycles = pr.countReviewRounds();
                    return reviewCycles >= thresholds.warning();
                })
                .sorted((a, b) -> Integer.compare(b.countReviewRounds(), a.countReviewRounds()))
                .limit(50)
                .map(pr -> toAffectedItem(pr, thresholds))
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("reviewCycles", "Review Cycles"),
                buildColumnDef("commentsCount", "Comments")
        );
    }

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds) {
        int reviewCycles = pr.countReviewRounds();
        int commentsCount = pr.totalComments();
        String severity = reviewCycles >= thresholds.critical() ? "CRITICAL" : "WARNING";

        return buildPrAffectedItem(pr, severity, Map.of(
                "reviewCycles", reviewCycles,
                "commentsCount", commentsCount
        ));
    }
}
