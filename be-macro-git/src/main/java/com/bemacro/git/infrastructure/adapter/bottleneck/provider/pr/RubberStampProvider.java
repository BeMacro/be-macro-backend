package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.integration.core.presentation.model.ReviewState;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Provider for RUBBER_STAMP bottleneck affected items.
 * Shows PRs that were approved very quickly with minimal or no comments.
 * Uses inverted logic: filters PRs where time-to-approve <= warning threshold.
 */
@Component
public class RubberStampProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "RUBBER_STAMP";
    private static final double DEFAULT_WARNING_THRESHOLD = 5.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 2.0;

    public RubberStampProvider(
            DevelopmentAnalysisRepository analysisRepository,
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
                .filter(pr -> hasQuickApproval(pr, thresholds.warning()))
                .sorted((a, b) -> Long.compare(getTimeToApproveMinutes(a), getTimeToApproveMinutes(b)))
                .limit(50)
                .map(pr -> {
                    long timeToApprove = getTimeToApproveMinutes(pr);
                    String severity = timeToApprove <= thresholds.critical() ? "CRITICAL" : "WARNING";

                    return buildPrAffectedItem(pr, severity, Map.of(
                            "reviewer", getFirstApprover(pr) != null ? getFirstApprover(pr) : "",
                            "timeToApprove", timeToApprove,
                            "commentsCount", pr.totalComments()
                    ));
                })
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("reviewer", "Reviewer"),
                buildColumnDef("timeToApprove", "Time to Approve (min)"),
                buildColumnDef("commentsCount", "Comments")
        );
    }

    private boolean hasQuickApproval(PullRequest pr, double thresholdMinutes) {
        if (pr.getReviews().isEmpty() || pr.getCreatedAt() == null) {
            return false;
        }

        return pr.getReviews().stream()
                .filter(r -> r.getState() == ReviewState.APPROVED)
                .filter(r -> r.getSubmittedAt() != null)
                .anyMatch(r -> {
                    long minutes = Duration.between(pr.getCreatedAt(), r.getSubmittedAt()).toMinutes();
                    return minutes <= thresholdMinutes;
                });
    }

    private long getTimeToApproveMinutes(PullRequest pr) {
        if (pr.getReviews().isEmpty() || pr.getCreatedAt() == null) {
            return Long.MAX_VALUE;
        }

        return pr.getReviews().stream()
                .filter(r -> r.getState() == ReviewState.APPROVED)
                .filter(r -> r.getSubmittedAt() != null)
                .mapToLong(r -> Duration.between(pr.getCreatedAt(), r.getSubmittedAt()).toMinutes())
                .min()
                .orElse(Long.MAX_VALUE);
    }

    private String getFirstApprover(PullRequest pr) {
        return pr.getReviews().stream()
                .filter(r -> r.getState() == ReviewState.APPROVED)
                .filter(r -> r.getSubmittedAt() != null)
                .min((a, b) -> a.getSubmittedAt().compareTo(b.getSubmittedAt()))
                .map(r -> r.getReviewer() != null ? r.getReviewer().name() : null)
                .orElse(null);
    }
}
