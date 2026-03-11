package com.bemacro.git.infrastructure.adapter.bottleneck.provider.reviewer;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.entity.PullRequestReview;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.GitBottleneckProvider;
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
import java.util.stream.Collectors;

/**
 * Provider for REVIEWER_OVERLOAD bottleneck affected items.
 * Shows reviewers who have too many assigned PRs to review.
 */
@Component
@RequiredArgsConstructor
public class ReviewerOverloadProvider implements GitBottleneckProvider {

    private static final String RULE_CODE = "REVIEWER_OVERLOAD";
    private static final double DEFAULT_WARNING_THRESHOLD = 5.0; // 5 assigned PRs
    private static final double DEFAULT_CRITICAL_THRESHOLD = 10.0; // 10 assigned PRs

    private final DevelopmentAnalysisRepository analysisRepository;
    private final PullRequestRepository pullRequestRepository;
    private final RuleEvaluationService ruleEvaluationService;

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    public List<AffectedItemDto> provide(BottleneckWidgetRequest request, Instant rangeStart, Instant rangeEnd) {
        return getAffectedItems(request.getAnalysisId(), rangeStart, rangeEnd);
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId).orElse(null);
        if (analysis == null) {
            return List.of();
        }

        Thresholds thresholds = getThresholds(analysisId);
        List<PullRequest> prs = getPullRequestsForAnalysis(analysis, rangeStart, rangeEnd);

        // Aggregate reviews by reviewer
        Map<String, ReviewerStats> reviewerStatsMap = new HashMap<>();

        for (PullRequest pr : prs) {
            for (PullRequestReview review : pr.getReviews()) {
                if (review.getReviewer() == null) continue;

                String reviewerName = review.getReviewer().name();
                String reviewerEmail = review.getReviewer().email();
                String key = reviewerEmail != null ? reviewerEmail : reviewerName;

                if (key == null) continue;

                ReviewerStats stats = reviewerStatsMap.computeIfAbsent(key,
                        k -> new ReviewerStats(reviewerName, reviewerEmail));

                stats.totalPrsAssigned++;

                // Check if this is a pending review (PR still open)
                if (pr.getState() != null && "OPEN".equalsIgnoreCase(pr.getState().name())) {
                    stats.pendingReviews++;
                }

                // Track review time if review is completed
                if (review.getSubmittedAt() != null && pr.getCreatedAt() != null) {
                    long hours = Duration.between(pr.getCreatedAt(), review.getSubmittedAt()).toHours();
                    stats.totalReviewTimeHours += hours;
                    stats.completedReviews++;
                }
            }
        }

        return reviewerStatsMap.values().stream()
                .filter(stats -> stats.totalPrsAssigned >= thresholds.warning)
                .sorted((a, b) -> Integer.compare(b.totalPrsAssigned, a.totalPrsAssigned))
                .limit(50)
                .map(stats -> toAffectedItem(stats, thresholds))
                .toList();
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                TableWidgetData.ColumnDef.builder()
                        .title("Reviewer")
                        .dataIndex("reviewerName")
                        .key("reviewerName")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Assigned PRs")
                        .dataIndex("assignedPrsCount")
                        .key("assignedPrsCount")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Pending Reviews")
                        .dataIndex("pendingReviews")
                        .key("pendingReviews")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Avg Review Time (hours)")
                        .dataIndex("avgReviewTime")
                        .key("avgReviewTime")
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

    private static class ReviewerStats {
        String name;
        String email;
        int totalPrsAssigned = 0;
        int pendingReviews = 0;
        int completedReviews = 0;
        long totalReviewTimeHours = 0;

        ReviewerStats(String name, String email) {
            this.name = name;
            this.email = email;
        }

        long avgReviewTimeHours() {
            return completedReviews > 0 ? totalReviewTimeHours / completedReviews : 0;
        }
    }

    private AffectedItemDto toAffectedItem(ReviewerStats stats, Thresholds thresholds) {
        String severity = stats.totalPrsAssigned >= thresholds.critical ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("reviewerName", stats.name);
        metadata.put("assignedPrsCount", stats.totalPrsAssigned);
        metadata.put("pendingReviews", stats.pendingReviews);
        metadata.put("avgReviewTime", stats.avgReviewTimeHours());

        return AffectedItemDto.builder()
                .id(stats.email != null ? stats.email : stats.name)
                .displayName(stats.name != null ? stats.name : stats.email)
                .subjectType("PERSON")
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
