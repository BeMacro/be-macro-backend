package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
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
 * Abstract base class for commit-based bottleneck rule providers.
 * Consolidates common patterns: threshold loading, commit fetching,
 * base column definitions, and affected item building.
 */
public abstract class AbstractCommitRuleProvider implements BottleneckAffectedItemsProvider {

    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final CommitRepository commitRepository;
    protected final RuleEvaluationService ruleEvaluationService;

    protected AbstractCommitRuleProvider(
            DevelopmentAnalysisRepository analysisRepository,
            CommitRepository commitRepository,
            RuleEvaluationService ruleEvaluationService) {
        this.analysisRepository = analysisRepository;
        this.commitRepository = commitRepository;
        this.ruleEvaluationService = ruleEvaluationService;
    }

    /**
     * Constructor for providers that don't use thresholds.
     */
    protected AbstractCommitRuleProvider(
            DevelopmentAnalysisRepository analysisRepository,
            CommitRepository commitRepository) {
        this.analysisRepository = analysisRepository;
        this.commitRepository = commitRepository;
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
        List<Commit> commits = fetchCommits(analysis, rangeStart, rangeEnd);
        return evaluateAndCollect(analysis, commits, thresholds);
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        List<TableWidgetData.ColumnDef> columns = new ArrayList<>(baseCommitColumns());
        columns.addAll(getRuleSpecificColumns());
        return columns;
    }

    // ==================== Abstract Methods ====================

    protected abstract double getDefaultWarningThreshold();

    protected abstract double getDefaultCriticalThreshold();

    /**
     * Evaluate commits against the rule and return affected items.
     * The analysis parameter is provided for providers that need settings access.
     */
    protected abstract List<AffectedItemDto> evaluateAndCollect(
            DevelopmentAnalysis analysis, List<Commit> commits, Thresholds thresholds);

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

    protected List<Commit> fetchCommits(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        CommitFilterCriteria.CommitFilterCriteriaBuilder builder = CommitFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .authorDateFrom(rangeStart)
                .authorDateTo(rangeEnd);

        String selectionMode = analysis.getSelectionMode();
        if ("SINGLE_REPO".equals(selectionMode) ||
                (selectionMode == null && analysis.getRepositoryFullName() != null
                        && !"*".equals(analysis.getRepositoryFullName()))) {
            builder.repositoryFullName(analysis.getRepositoryFullName());
        } else if ("FILTER_BY_ORG".equals(selectionMode) && analysis.getOrganization() != null) {
            builder.repositoryFullNamePrefix(analysis.getOrganization() + "/");
        }

        return commitRepository.find(builder.build(), Pageable.unpaged()).getContent();
    }

    /**
     * Base commit columns shared by all providers: Date, SHA, Message, Author, Organization, Repository.
     */
    protected List<TableWidgetData.ColumnDef> baseCommitColumns() {
        return List.of(
                col("date", "Date"),
                TableWidgetData.ColumnDef.builder()
                        .title("SHA").dataIndex("shortSha").key("sha").sorter(false).build(),
                col("message", "Message"),
                col("author", "Author"),
                col("organization", "Organization"),
                col("repository", "Repository")
        );
    }

    /**
     * Builds an AffectedItemDto for a commit with common fields pre-populated.
     */
    protected AffectedItemDto buildCommitAffectedItem(Commit commit, String severity, Map<String, Object> ruleMetadata) {
        String sha = commit.getId() != null ? commit.getId().value() : null;
        String shortSha = commit.shortSha();

        String[] orgRepo = parseOrgAndRepo(commit.getRepositoryFullName());

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("sha", sha);
        metadata.put("shortSha", shortSha);
        metadata.put("message", commit.getMessage());
        metadata.put("author", commit.getAuthor() != null ? commit.getAuthor().name() : null);
        metadata.put("date", commit.getAuthorDate() != null ? commit.getAuthorDate().toString() : null);
        metadata.put("organization", orgRepo[0]);
        metadata.put("repository", orgRepo[1]);
        metadata.putAll(ruleMetadata);

        String displayName = commit.getMessage() != null
                ? (commit.getMessage().length() > 80
                ? commit.getMessage().substring(0, 77) + "..."
                : commit.getMessage())
                : (shortSha != null ? shortSha : "unknown");

        return AffectedItemDto.builder()
                .id(sha)
                .displayName(displayName)
                .url(commit.getWebUrl())
                .subjectType("COMMIT")
                .severity(severity)
                .metadata(metadata)
                .build();
    }

    protected String[] parseOrgAndRepo(String repositoryFullName) {
        if (repositoryFullName != null && repositoryFullName.contains("/")) {
            String[] parts = repositoryFullName.split("/", 2);
            return new String[]{parts[0], parts[1]};
        }
        return new String[]{null, null};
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
