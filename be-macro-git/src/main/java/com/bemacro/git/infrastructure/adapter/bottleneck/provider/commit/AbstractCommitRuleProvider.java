package com.bemacro.git.infrastructure.adapter.bottleneck.provider.commit;

import com.bemacro.bottleneck.application.port.output.RuleEvaluationService;
import com.bemacro.bottleneck.domain.dto.AffectedItemDto;
import com.bemacro.bottleneck.domain.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.GitBottleneckProvider;
import com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;
import com.bemacro.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Base class for commit-based bottleneck rules.
 */
@RequiredArgsConstructor
public abstract class AbstractCommitRuleProvider implements GitBottleneckProvider {

    protected final CommitRepository commitRepository;
    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final RuleEvaluationService ruleEvaluationService;

    @Override
    public List<BottleneckResultDto> provide(BottleneckWidgetRequest request, Instant rangeStart, Instant rangeEnd) {
        UUID analysisId = request.getAnalysisId();
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("DevelopmentAnalysis", analysisId));

        List<Commit> commits = BottleneckProviderSupport.fetchCommitsForAnalysis(commitRepository, analysis, rangeStart, rangeEnd);
        if (commits.isEmpty()) {
            return List.of();
        }

        Thresholds thresholds = hasThresholds() ? getThresholds(analysisId) : Thresholds.NONE;
        return evaluateAndCollect(analysis, commits, thresholds);
    }

    protected abstract List<AffectedItemDto> evaluateAndCollect(
            DevelopmentAnalysis analysis, List<Commit> commits, Thresholds thresholds);

    protected abstract String getRuleCode();

    protected boolean hasThresholds() {
        return true;
    }

    protected Thresholds getThresholds(UUID analysisId) {
        return BottleneckProviderSupport.loadThresholds(ruleEvaluationService, analysisId, getRuleCode(), getDefaultWarning(), getDefaultCritical());
    }

    protected abstract double getDefaultWarning();
    protected abstract double getDefaultCritical();

    protected ColumnDef col(String key, String title) {
        return BottleneckProviderSupport.buildColumnDef(key, title);
    }
}
