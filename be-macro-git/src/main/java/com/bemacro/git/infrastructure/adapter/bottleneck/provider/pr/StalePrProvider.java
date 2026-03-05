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

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Provider for STALE_PR bottleneck affected items.
 * Shows PRs that have been open without activity for too long.
 */
@Component
@RequiredArgsConstructor
public class StalePrProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "STALE_PR";
    private static final double DEFAULT_WARNING_THRESHOLD = 7.0; // 7 days
    private static final double DEFAULT_CRITICAL_THRESHOLD = 14.0; // 14 days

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
        Instant now = Instant.now();

        return prs.stream()
                .filter(pr -> pr.getState() != null && "OPEN".equalsIgnoreCase(pr.getState().name()))
                .filter(pr -> {
                    long daysStale = getDaysStale(pr, now);
                    return daysStale >= thresholds.warning;
                })
                .sorted((a, b) -> Long.compare(getDaysStale(b, now), getDaysStale(a, now)))
                .limit(50)
                .map(pr -> toAffectedItem(pr, thresholds, now))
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
                        .title("Last Activity")
                        .dataIndex("lastActivityDate")
                        .key("lastActivityDate")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Days Stale")
                        .dataIndex("daysStale")
                        .key("daysStale")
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

    private long getDaysStale(PullRequest pr, Instant now) {
        Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();
        if (lastActivity == null) return 0;
        return Duration.between(lastActivity, now).toDays();
    }

    private AffectedItemDto toAffectedItem(PullRequest pr, Thresholds thresholds, Instant now) {
        long daysStale = getDaysStale(pr, now);
        String severity = daysStale >= thresholds.critical ? "CRITICAL" : "WARNING";

        Instant lastActivity = pr.getUpdatedAt() != null ? pr.getUpdatedAt() : pr.getCreatedAt();

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("number", pr.getNumber());
        metadata.put("title", pr.getTitle());
        metadata.put("author", pr.getAuthor() != null ? pr.getAuthor().name() : null);
        metadata.put("createdAt", pr.getCreatedAt() != null ? pr.getCreatedAt().toString() : null);
        metadata.put("lastActivityDate", lastActivity != null ? lastActivity.toString() : null);
        metadata.put("daysStale", daysStale);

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
