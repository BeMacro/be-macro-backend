package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckAffectedItemsProvider;
import com.bemacro.integration.core.presentation.model.ReviewState;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Provider for RUBBER_STAMP bottleneck affected items.
 * Shows PRs that were approved very quickly with minimal or no comments.
 */
@Component
@RequiredArgsConstructor
public class RubberStampProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "RUBBER_STAMP";
    private static final double DEFAULT_WARNING_THRESHOLD = 5.0; // 5 minutes
    private static final double DEFAULT_CRITICAL_THRESHOLD = 2.0; // 2 minutes

    private final DevelopmentAnalysisRepository analysisRepository;
    private final PullRequestRepository pullRequestRepository;
    private final RuleEvaluationService ruleEvaluationService;

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId).orElse(null);
        if (analysis == null) {
            return List.of();
        }

        Thresholds thresholds = getThresholds(analysisId);
        List<PullRequest> prs = getPullRequestsForAnalysis(analysis, rangeStart, rangeEnd);

        return prs.stream()
                .filter(pr -> hasQuickApproval(pr, thresholds.warning))
                .sorted((a, b) -> Long.compare(getTimeToApproveMinutes(a), getTimeToApproveMinutes(b)))
                .limit(50)
                .map(pr -> toAffectedItem(pr, thresholds))
                .toList();
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                TableWidgetData.ColumnDef.builder()
                        .title("Created")
                        .dataIndex("createdAt")
                        .key("createdAt")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("PR")
                        .dataIndex("number")
                        .key("number")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Title")
                        .dataIndex("title")
                        .key("title")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Author")
                        .dataIndex("author")
                        .key("author")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Reviewer")
                        .dataIndex("reviewer")
                        .key("reviewer")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Time to Approve (min)")
                        .dataIndex("timeToApprove")
                        .key("timeToApprove")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Comments")
                        .dataIndex("commentsCount")
                        .key("commentsCount")
                        .sorter(true)
                        .build()
        );
    }

    private record Thresholds(double warning, double critical) {}

    private Thresholds getThresholds(UUID analysisId) {
        var ruleOpt = ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", analysisId).stream()
                .filter(r -> RULE_CODE.equals(r.getRule().getCode()))
                .findFirst();

        double warning = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveWarningThreshold)
                .orElse(DEFAULT_WARNING_THRESHOLD);
        double critical = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveCriticalThreshold)
                .orElse(DEFAULT_CRITICAL_THRESHOLD);

        return new Thresholds(warning, critical);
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

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds) {
        long timeToApprove = getTimeToApproveMinutes(pr);
        String severity = timeToApprove <= thresholds.critical ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("number", pr.getNumber());
        metadata.put("title", pr.getTitle());
        metadata.put("author", pr.getAuthor() != null ? pr.getAuthor().name() : null);
        metadata.put("createdAt", pr.getCreatedAt() != null ? pr.getCreatedAt().toString() : null);
        metadata.put("reviewer", getFirstApprover(pr));
        metadata.put("timeToApprove", timeToApprove);
        metadata.put("commentsCount", pr.totalComments());

        String displayName = pr.getTitle() != null
                ? (pr.getTitle().length() > 80 ? pr.getTitle().substring(0, 77) + "..." : pr.getTitle())
                : "#" + pr.getNumber();

        return AffectedItemDto.builder()
                .id(pr.getId() != null ? pr.getId().toString() : null)
                .displayName(displayName)
                .url(pr.getWebUrl())
                .subjectType("PR")
                .severity(severity)
                .metadata(metadata)
                .build();
    }

    private List<PullRequest> getPullRequestsForAnalysis(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .createdAtFrom(rangeStart)
                .createdAtTo(rangeEnd)
                .build();

        return pullRequestRepository.find(criteria, Pageable.unpaged()).getContent();
    }
}
