package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckAffectedItemsProvider;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Provider for SLOW_PICKUP bottleneck affected items.
 * Shows PRs that waited too long before first review.
 */
@Component
@RequiredArgsConstructor
public class SlowPickupProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "SLOW_PICKUP";
    private static final double DEFAULT_WARNING_THRESHOLD = 24.0; // 24 hours
    private static final double DEFAULT_CRITICAL_THRESHOLD = 48.0; // 48 hours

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
                .filter(pr -> {
                    Long waitHours = pr.timeToFirstReviewHours();
                    return waitHours != null && waitHours >= thresholds.warning;
                })
                .sorted((a, b) -> {
                    Long waitA = a.timeToFirstReviewHours();
                    Long waitB = b.timeToFirstReviewHours();
                    if (waitA == null) return 1;
                    if (waitB == null) return -1;
                    return Long.compare(waitB, waitA); // Descending
                })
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
                        .title("First Review")
                        .dataIndex("firstReviewDate")
                        .key("firstReviewDate")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Wait Time (h)")
                        .dataIndex("waitTimeHours")
                        .key("waitTimeHours")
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

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds) {
        Long waitHours = pr.timeToFirstReviewHours();
        String severity = (waitHours != null && waitHours >= thresholds.critical) ? "CRITICAL" : "WARNING";

        // Get first review date
        Instant firstReviewDate = pr.getReviews().stream()
                .map(r -> r.getSubmittedAt())
                .filter(java.util.Objects::nonNull)
                .min(Instant::compareTo)
                .orElse(null);

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("number", pr.getNumber());
        metadata.put("title", pr.getTitle());
        metadata.put("author", pr.getAuthor() != null ? pr.getAuthor().name() : null);
        metadata.put("createdAt", pr.getCreatedAt() != null ? pr.getCreatedAt().toString() : null);
        metadata.put("firstReviewDate", firstReviewDate != null ? firstReviewDate.toString() : null);
        metadata.put("waitTimeHours", waitHours);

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
