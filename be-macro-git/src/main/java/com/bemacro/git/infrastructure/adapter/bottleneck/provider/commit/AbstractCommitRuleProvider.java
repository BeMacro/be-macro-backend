package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.GitBottleneckProvider;
import com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;
import com.bemacro.exception.ResourceNotFoundException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Base class for commit-based bottleneck rules.
 */
public abstract class AbstractCommitRuleProvider implements GitBottleneckProvider {

    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final CommitRepository commitRepository;
    protected final RuleEvaluationService ruleEvaluationService;

    protected AbstractCommitRuleProvider(DevelopmentAnalysisRepository analysisRepository,
                                         CommitRepository commitRepository,
                                         RuleEvaluationService ruleEvaluationService) {
        this.analysisRepository = analysisRepository;
        this.commitRepository = commitRepository;
        this.ruleEvaluationService = ruleEvaluationService;
    }

    protected AbstractCommitRuleProvider(DevelopmentAnalysisRepository analysisRepository,
                                         CommitRepository commitRepository) {
        this(analysisRepository, commitRepository, null);
    }

    @Override
    public List<AffectedItemDto> provide(BottleneckWidgetRequest request, Instant rangeStart, Instant rangeEnd) {
        return getAffectedItems(request.getAnalysisId(), rangeStart, rangeEnd);
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(contextId)
                .orElseThrow(() -> new ResourceNotFoundException("DevelopmentAnalysis", contextId));

        List<Commit> commits = BottleneckProviderSupport.fetchCommitsForAnalysis(commitRepository, analysis, rangeStart, rangeEnd);
        if (commits.isEmpty()) {
            return List.of();
        }

        Thresholds thresholds = hasThresholds() ? getThresholds(contextId) : Thresholds.NONE;
        return evaluateAndCollect(analysis, commits, thresholds);
    }

    @Override
    public List<ColumnDef> getColumns() {
        List<ColumnDef> columns = new ArrayList<>();
        columns.add(buildColumnDef("date", "Date"));
        columns.add(buildColumnDef("shortSha", "SHA"));
        columns.add(buildColumnDef("message", "Message"));
        columns.add(buildColumnDef("author", "Author"));
        columns.add(buildColumnDef("repository", "Repository"));
        columns.addAll(getRuleSpecificColumns());
        return columns;
    }

    protected abstract List<AffectedItemDto> evaluateAndCollect(
            DevelopmentAnalysis analysis, List<Commit> commits, Thresholds thresholds);

    protected abstract double getDefaultWarningThreshold();
    protected abstract double getDefaultCriticalThreshold();

    protected abstract List<ColumnDef> getRuleSpecificColumns();

    protected boolean hasThresholds() {
        return true;
    }

    protected Thresholds getThresholds(UUID analysisId) {
        if (ruleEvaluationService == null) {
            return new Thresholds(getDefaultWarningThreshold(), getDefaultCriticalThreshold());
        }
        return BottleneckProviderSupport.loadThresholds(
                ruleEvaluationService, analysisId, getRuleCode(),
                getDefaultWarningThreshold(), getDefaultCriticalThreshold());
    }

    protected AffectedItemDto buildCommitAffectedItem(Commit commit, String severity, Map<String, Object> ruleMetadata) {
        String sha = commit.getId() != null ? commit.getId().value() : "";
        String shortSha = sha.length() > 7 ? sha.substring(0, 7) : sha;

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("date", commit.getAuthorDate() != null ? commit.getAuthorDate().toString() : "");
        metadata.put("shortSha", shortSha);
        metadata.put("sha", sha);
        metadata.put("message", commit.getMessage() != null ? BottleneckProviderSupport.truncateFromStart(commit.getMessage(), 80) : "");
        metadata.put("author", commit.getAuthor() != null ? commit.getAuthor().name() : "");
        metadata.put("repository", commit.getRepositoryFullName() != null ? commit.getRepositoryFullName() : "");
        metadata.putAll(ruleMetadata);

        return AffectedItemDto.builder()
                .id(sha)
                .displayName(shortSha)
                .subjectType("COMMIT")
                .severity(severity)
                .metadata(metadata)
                .build();
    }

    protected static ColumnDef buildColumnDef(String key, String title) {
        return BottleneckProviderSupport.buildColumnDef(key, title);
    }
}
