package com.bemacro.git.infrastructure.adapter.bottleneck.provider.file;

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Base class for file-based bottleneck rules.
 */
public abstract class AbstractFileRuleProvider implements GitBottleneckProvider {

    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final CommitRepository commitRepository;
    protected final RuleEvaluationService ruleEvaluationService;

    protected AbstractFileRuleProvider(DevelopmentAnalysisRepository analysisRepository,
                                       CommitRepository commitRepository,
                                       RuleEvaluationService ruleEvaluationService) {
        this.analysisRepository = analysisRepository;
        this.commitRepository = commitRepository;
        this.ruleEvaluationService = ruleEvaluationService;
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

        Thresholds thresholds = getThresholds(contextId);
        return evaluateAndCollect(commits, thresholds);
    }

    protected abstract List<AffectedItemDto> evaluateAndCollect(List<Commit> commits, Thresholds thresholds);

    protected abstract double getDefaultWarningThreshold();
    protected abstract double getDefaultCriticalThreshold();

    protected Thresholds getThresholds(UUID analysisId) {
        return BottleneckProviderSupport.loadThresholds(
                ruleEvaluationService, analysisId, getRuleCode(),
                getDefaultWarningThreshold(), getDefaultCriticalThreshold());
    }

    protected AffectedItemDto buildFileAffectedItem(String filePath, String severity, Map<String, Object> ruleMetadata) {
        Map<String, Object> metadata = new HashMap<>(ruleMetadata);

        return AffectedItemDto.builder()
                .id(filePath)
                .displayName(BottleneckProviderSupport.truncateFromEnd(filePath, 60))
                .subjectType("FILE")
                .severity(severity)
                .metadata(metadata)
                .build();
    }

    protected static ColumnDef buildColumnDef(String key, String title) {
        return BottleneckProviderSupport.buildColumnDef(key, title);
    }
}
