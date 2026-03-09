package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckAffectedItemsProvider;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Abstract base class for PR-based bottleneck rule providers.
 * Consolidates common patterns: threshold loading, PR fetching,
 * base column definitions, and affected item building.
 */
public abstract class AbstractPrRuleProvider implements BottleneckAffectedItemsProvider {

    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final PullRequestRepository pullRequestRepository;
    protected final RuleEvaluationService ruleEvaluationService;

    protected AbstractPrRuleProvider(
            DevelopmentAnalysisRepository analysisRepository,
            PullRequestRepository pullRequestRepository,
            RuleEvaluationService ruleEvaluationService) {
        this.analysisRepository = analysisRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.ruleEvaluationService = ruleEvaluationService;
    }

    /**
     * Constructor for providers that don't use thresholds.
     */
    protected AbstractPrRuleProvider(
            DevelopmentAnalysisRepository analysisRepository,
            PullRequestRepository pullRequestRepository) {
        this.analysisRepository = analysisRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.ruleEvaluationService = null;
    }

    // ==================== Template Method ====================

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId).orElse(null);
        if (analysis == null) {
            return List.of();
        }

        Thresholds thresholds = hasThresholds() ? getThresholds(analysisId) : Thresholds.NONE;
        List<PullRequest> prs = fetchPullRequests(analysis, rangeStart, rangeEnd);
        return evaluateAndCollect(prs, thresholds);
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        List<TableWidgetData.ColumnDef> columns = new ArrayList<>(basePrColumns());
        columns.addAll(getRuleSpecificColumns());
        return columns;
    }

    // ==================== Abstract Methods ====================

    protected abstract double getDefaultWarningThreshold();

    protected abstract double getDefaultCriticalThreshold();

    /**
     * Evaluate PRs against the rule and return affected items.
     * Each concrete provider implements its own filtering, sorting, and mapping logic.
     */
    protected abstract List<AffectedItemDto> evaluateAndCollect(List<PullRequest> prs, Thresholds thresholds);

    /**
     * Returns rule-specific columns (beyond the 4 base PR columns).
     */
    protected abstract List<TableWidgetData.ColumnDef> getRuleSpecificColumns();

    // ==================== Shared Utilities ====================

    public record Thresholds(double warning, double critical) {
        public static final Thresholds NONE = new Thresholds(0, 0);
    }

    protected boolean hasThresholds() {
        return ruleEvaluationService != null;
    }

    protected Thresholds getThresholds(UUID analysisId) {
        var ruleOpt = ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", analysisId).stream()
                .filter(r -> getRuleCode().equals(r.getRule().getCode()))
                .findFirst();

        double warning = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveWarningThreshold)
                .orElse(getDefaultWarningThreshold());
        double critical = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveCriticalThreshold)
                .orElse(getDefaultCriticalThreshold());

        return new Thresholds(warning, critical);
    }

    protected List<PullRequest> fetchPullRequests(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .createdAtFrom(rangeStart)
                .createdAtTo(rangeEnd)
                .build();
        return pullRequestRepository.find(criteria, Pageable.unpaged()).getContent();
    }

    /**
     * Base PR columns shared by all providers: Created, PR, Title, Author.
     */
    protected List<TableWidgetData.ColumnDef> basePrColumns() {
        return List.of(
                col("createdAt", "Created"),
                col("number", "PR"),
                col("title", "Title"),
                col("author", "Author")
        );
    }

    /**
     * Builds an AffectedItemDto for a PR with common fields pre-populated.
     * Rule-specific metadata entries are merged in from ruleMetadata.
     */
    protected AffectedItemDto buildPrAffectedItem(PullRequest pr, String severity, Map<String, Object> ruleMetadata) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("number", pr.getNumber());
        metadata.put("title", pr.getTitle());
        metadata.put("author", pr.getAuthor() != null ? pr.getAuthor().name() : null);
        metadata.put("createdAt", pr.getCreatedAt() != null ? pr.getCreatedAt().toString() : null);
        metadata.putAll(ruleMetadata);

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

    protected TableWidgetData.ColumnDef col(String dataIndex, String title) {
        return TableWidgetData.ColumnDef.builder()
                .title(title)
                .dataIndex(dataIndex)
                .key(dataIndex)
                .sorter(true)
                .build();
    }
}
