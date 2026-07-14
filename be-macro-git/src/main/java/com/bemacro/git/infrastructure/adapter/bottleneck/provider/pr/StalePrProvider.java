package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.exception.ErrorCode;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.exception.GitException;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Provider for STALE_PR bottleneck affected items.
 * Shows PRs that have been open without activity for too long.
 * Overrides getAffectedItems because it only evaluates OPEN PRs and uses Instant.now() for staleness.
 */
@Component
public class StalePrProvider extends AbstractPrRuleProvider {

    private static final String RULE_CODE = "STALE_PR";
    private static final double DEFAULT_WARNING_THRESHOLD = 7.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 14.0;

    public StalePrProvider(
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
    public List<AffectedItemDto> getAffectedItems(UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId).orElse(null);
        if (analysis == null) {
            return List.of();
        }

        Thresholds thresholds = getThresholds(analysisId);
        List<PullRequest> prs = fetchPullRequests(analysis, rangeStart, rangeEnd);
        Instant now = Instant.now();

        return prs.stream()
                .filter(pr -> pr.getState() != null && "OPEN".equalsIgnoreCase(pr.getState().name()))
                .filter(pr -> {
                    long daysStale = getDaysStale(pr, now);
                    return daysStale >= thresholds.warning();
                })
                .sorted((a, b) -> Long.compare(getDaysStale(b, now), getDaysStale(a, now)))
                .limit(50)
                .map(pr -> toAffectedItem(pr, thresholds, now))
                .toList();
    }

    @Override
    protected List<AffectedItemDto> evaluateAndCollect(List<PullRequest> prs, Thresholds thresholds) {
        // Not used — getAffectedItems is overridden to inject Instant.now()
        throw new GitException(ErrorCode.NOT_IMPLEMENTED, "error.stalePrProviderDirectEvaluateAndCollectNotSupported");
    }

    @Override
    protected List<TableWidgetData.ColumnDef> getRuleSpecificColumns() {
        return List.of(
                buildColumnDef("lastActivityDate", "Last Activity"),
                buildColumnDef("daysStale", "Days Stale")
        );
    }

    private long getDaysStale(PullRequest pr, Instant now) {
        Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();
        if (lastActivity == null) return 0;
        return Duration.between(lastActivity, now).toDays();
    }

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds, Instant now) {
        long daysStale = getDaysStale(pr, now);
        String severity = daysStale >= thresholds.critical() ? "CRITICAL" : "WARNING";

        Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();

        Map<String, Object> ruleMetadata = new HashMap<>();
        ruleMetadata.put("lastActivityDate", lastActivity != null ? lastActivity.toString() : null);
        ruleMetadata.put("daysStale", daysStale);

        return buildPrAffectedItem(pr, severity, ruleMetadata);
    }
}
