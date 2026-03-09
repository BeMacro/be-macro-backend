package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.bottleneck.application.port.output.RuleEvaluationService;
import com.bemacro.bottleneck.domain.dto.AffectedItemDto;
import com.bemacro.bottleneck.domain.dto.BottleneckResultDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.GitBottleneckProvider;
import com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;
import com.bemacro.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Base class for PR-based bottleneck rules.
 */
@RequiredArgsConstructor
public abstract class AbstractPrRuleProvider implements GitBottleneckProvider {

    protected final PullRequestRepository pullRequestRepository;
    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final RuleEvaluationService ruleEvaluationService;

    @Override
    public List<BottleneckResultDto> provide(BottleneckWidgetRequest request, Instant rangeStart, Instant rangeEnd) {
        UUID analysisId = request.getAnalysisId();
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("DevelopmentAnalysis", analysisId));

        List<PullRequest> prs = fetchPullRequests(analysis, rangeStart, rangeEnd);
        if (prs.isEmpty()) {
            return List.of();
        }

        Thresholds thresholds = getThresholds(analysisId);
        return evaluateAndCollect(prs, thresholds);
    }

    protected abstract List<AffectedItemDto> evaluateAndCollect(List<PullRequest> prs, Thresholds thresholds);

    protected abstract String getRuleCode();

    protected Thresholds getThresholds(UUID analysisId) {
        return BottleneckProviderSupport.loadThresholds(ruleEvaluationService, analysisId, getRuleCode(), getDefaultWarning(), getDefaultCritical());
    }

    protected abstract double getDefaultWarning();
    protected abstract double getDefaultCritical();

    protected List<PullRequest> fetchPullRequests(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        PullRequestFilterCriteria.PullRequestFilterCriteriaBuilder builder = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .createdAtFrom(rangeStart)
                .createdAtTo(rangeEnd);

        String repoFullName = analysis.getRepositoryFullName();
        String selectionMode = analysis.getSelectionMode();

        if ("SINGLE_REPO".equals(selectionMode) && StringUtils.isNotEmpty(repoFullName)) {
            builder.targetRepoFullName(repoFullName);
        } else if ("FILTER_BY_ORG".equals(selectionMode) && repoFullName != null && repoFullName.endsWith("/*")) {
            String prefix = repoFullName.substring(0, repoFullName.length() - 2);
            builder.targetRepoFullNamePrefix(prefix);
        }

        return pullRequestRepository.find(builder.build(), org.springframework.data.domain.Pageable.unpaged()).getContent();
    }

    protected ColumnDef col(String key, String title) {
        return BottleneckProviderSupport.buildColumnDef(key, title);
    }
}
