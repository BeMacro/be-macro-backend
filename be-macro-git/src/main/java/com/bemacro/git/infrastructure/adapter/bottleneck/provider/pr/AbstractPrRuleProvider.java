package com.bemacro.git.infrastructure.adapter.bottleneck.provider.pr;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.widget.BottleneckWidgetRequest;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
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
import org.apache.commons.lang3.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Base class for PR-based bottleneck rules.
 */
public abstract class AbstractPrRuleProvider implements GitBottleneckProvider {

    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final PullRequestRepository pullRequestRepository;
    protected final RuleEvaluationService ruleEvaluationService;

    protected AbstractPrRuleProvider(DevelopmentAnalysisRepository analysisRepository,
                                     PullRequestRepository pullRequestRepository,
                                     RuleEvaluationService ruleEvaluationService) {
        this.analysisRepository = analysisRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.ruleEvaluationService = ruleEvaluationService;
    }

    protected AbstractPrRuleProvider(DevelopmentAnalysisRepository analysisRepository,
                                     PullRequestRepository pullRequestRepository) {
        this(analysisRepository, pullRequestRepository, null);
    }

    @Override
    public List<AffectedItemDto> provide(BottleneckWidgetRequest request, Instant rangeStart, Instant rangeEnd) {
        return getAffectedItems(request.getAnalysisId(), rangeStart, rangeEnd);
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID contextId, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(contextId)
                .orElseThrow(() -> new ResourceNotFoundException("DevelopmentAnalysis", contextId));

        List<PullRequest> prs = fetchPullRequests(analysis, rangeStart, rangeEnd);
        if (prs.isEmpty()) {
            return List.of();
        }

        Thresholds thresholds = getThresholds(contextId);
        return evaluateAndCollect(prs, thresholds);
    }

    @Override
    public List<ColumnDef> getColumns() {
        List<ColumnDef> columns = new ArrayList<>();
        columns.add(buildColumnDef("number", "PR"));
        columns.add(buildColumnDef("title", "Title"));
        columns.add(buildColumnDef("author", "Author"));
        columns.add(buildColumnDef("createdAt", "Created"));
        columns.addAll(getRuleSpecificColumns());
        return columns;
    }

    protected abstract List<AffectedItemDto> evaluateAndCollect(List<PullRequest> prs, Thresholds thresholds);

    protected abstract double getDefaultWarningThreshold();
    protected abstract double getDefaultCriticalThreshold();

    protected abstract List<ColumnDef> getRuleSpecificColumns();

    protected Thresholds getThresholds(UUID analysisId) {
        if (ruleEvaluationService == null) {
            return new Thresholds(getDefaultWarningThreshold(), getDefaultCriticalThreshold());
        }
        return BottleneckProviderSupport.loadThresholds(
                ruleEvaluationService, analysisId, getRuleCode(),
                getDefaultWarningThreshold(), getDefaultCriticalThreshold());
    }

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

    protected AffectedItemDto buildPrAffectedItem(PullRequest pr, String severity, Map<String, Object> ruleMetadata) {
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("number", pr.getNumber());
        metadata.put("title", pr.getTitle() != null ? BottleneckProviderSupport.truncateFromStart(pr.getTitle(), 80) : "");
        metadata.put("author", pr.getAuthor() != null ? pr.getAuthor().name() : "");
        metadata.put("createdAt", pr.getCreatedAt() != null ? pr.getCreatedAt().toString() : "");
        if (pr.getWebUrl() != null) {
            metadata.put("url", pr.getWebUrl());
        }
        metadata.putAll(ruleMetadata);

        String displayName = pr.getNumber() != null ? "#" + pr.getNumber() : pr.getTitle();

        return AffectedItemDto.builder()
                .id(pr.getId() != null ? pr.getId().toString() : String.valueOf(pr.getNumber()))
                .displayName(displayName)
                .subjectType("PR")
                .severity(severity)
                .url(pr.getWebUrl())
                .metadata(metadata)
                .build();
    }

    protected static ColumnDef buildColumnDef(String key, String title) {
        return BottleneckProviderSupport.buildColumnDef(key, title);
    }
}
