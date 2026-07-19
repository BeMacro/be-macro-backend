package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.PullRequest;
import org.apache.commons.lang3.StringUtils;
import com.bemacro.git.domain.valueobject.constants.ReviewState;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provider for SLOW_AUTHOR_RESPONSE bottleneck affected items.
 * Shows PRs where the author is slow to respond to review comments.
 */
@Component
public class SlowAuthorResponseProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "SLOW_AUTHOR_RESPONSE";
    private static final double DEFAULT_WARNING_THRESHOLD = 24.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 48.0;

    public SlowAuthorResponseProvider(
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
                .filter(this::hasPendingComments)
                .filter(pr -> {
                    long avgResponseHours = estimateAvgResponseTime(pr);
                    return avgResponseHours >= thresholds.warning();
                })
                .sorted((a, b) -> Long.compare(estimateAvgResponseTime(b), estimateAvgResponseTime(a)))
                .limit(50)
                .map(pr -> {
                    long avgResponseTime = estimateAvgResponseTime(pr);
                    String severity = avgResponseTime >= thresholds.critical() ? "CRITICAL" : "WARNING";

                    return buildPrAffectedItem(pr, severity, Map.of(
                            "avgResponseTime", avgResponseTime,
                            "pendingComments", getPendingCommentCount(pr)
                    ));
                })
                .toList();
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("avgResponseTime", "Avg Response (hours)"),
                buildColumnDef("pendingComments", "Pending Comments")
        );
    }

    private boolean hasPendingComments(PullRequest pr) {
        return pr.getReviews().stream()
                .anyMatch(r -> r.getState() == ReviewState.CHANGES_REQUESTED);
    }

    private int getPendingCommentCount(PullRequest pr) {
        return (int) pr.getReviews().stream()
                .filter(r -> r.getState() == ReviewState.CHANGES_REQUESTED)
                .filter(r -> StringUtils.isNotBlank(r.getBody()))
                .count();
    }

    private long estimateAvgResponseTime(PullRequest pr) {
        int rounds = pr.countReviewRounds();
        if (rounds <= 1 || pr.getReviews().size() < 2) {
            var lastReview = pr.getReviews().stream()
                    .filter(r -> Objects.nonNull(r.getSubmittedAt()))
                    .max((a, b) -> a.getSubmittedAt().compareTo(b.getSubmittedAt()))
                    .orElse(null);

            if (Objects.nonNull(lastReview) && lastReview.getState() == ReviewState.CHANGES_REQUESTED) {
                return java.time.Duration.between(lastReview.getSubmittedAt(), Instant.now()).toHours();
            }
            return 0;
        }

        Long timeToFirstReview = pr.timeToFirstReviewHours();
        Long timeToMerge = pr.timeToMergeHours();
        if (Objects.nonNull(timeToFirstReview) && Objects.nonNull(timeToMerge) && rounds > 1) {
            return (timeToMerge - timeToFirstReview) / (rounds - 1);
        }

        return 0;
    }
}
