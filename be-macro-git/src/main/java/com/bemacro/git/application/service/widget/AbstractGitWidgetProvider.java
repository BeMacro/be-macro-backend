package com.bemacro.git.application.service.widget;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.BaseWidgetProvider;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Abstract base class for Git-related widget providers.
 * Extends BaseWidgetProvider for common utilities and adds Git-specific functionality
 * like commit/PR fetching and criteria building.
 */
@Slf4j
public abstract class AbstractGitWidgetProvider<T extends WidgetData> extends BaseWidgetProvider<T, WidgetRequest> {

    protected final CommitRepository commitRepository;
    protected final PullRequestRepository pullRequestRepository;
    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final DevelopmentAnalysisSettingsService developmentAnalysisSettingsService;

    protected AbstractGitWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService) {
        this.commitRepository = commitRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.analysisRepository = analysisRepository;
        this.developmentAnalysisSettingsService = developmentAnalysisSettingsService;
    }

    /**
     * Gets effective settings for the analysis in the request.
     * Used by subclasses for metric calculations.
     */
    protected DevelopmentAnalysisSettingsSnapshot getSettings(WidgetRequest request) {
        return developmentAnalysisSettingsService.getSettings(request.getAnalysisId());
    }

    @Override
    public Class<WidgetRequest> getRequestClass() {
        return WidgetRequest.class;
    }

    protected List<Commit> fetchCommits(WidgetRequest request) {
        CommitFilterCriteria criteria = buildCommitCriteria(request);
        List<Commit> content = commitRepository.find(criteria, org.springframework.data.domain.Pageable.unpaged())
                .getContent();

        boolean hasIdsFilter = getFilter(request, "ids") != null;
        if (CollectionUtils.isEmpty(content) && !hasIdsFilter && hasDateRange(request)) {
            log.info("fetchCommits: no commits in range {}..{}, falling back to all commits for analysis {}",
                    request.getDateRange().getStartDate(), request.getDateRange().getEndDate(),
                    request.getAnalysisId());
            criteria = buildCommitCriteriaWithoutDate(request);
            content = commitRepository.find(criteria, org.springframework.data.domain.Pageable.unpaged()).getContent();
        }

        log.info("fetchCommits analysis={} -> {} commits", request.getAnalysisId(), content.size());
        return content;
    }

    protected CommitFilterCriteria buildCommitCriteria(WidgetRequest request) {
        CommitFilterCriteria.CommitFilterCriteriaBuilder criteriaBuilder = CommitFilterCriteria.builder()
                .developmentAnalysisId(request.getAnalysisId());

        if (hasDateRange(request)) {
            Instant start = toStartOfDayLocal(request.getDateRange().getStartDate());
            Instant end = toEndOfDayLocal(request.getDateRange().getEndDate());
            criteriaBuilder.authorDateFrom(start).authorDateTo(end);
        }

        // Apply filters using base class utilities
        String sha = getFilterAsString(request, "sha");
        if (sha != null) {
            criteriaBuilder.commitShaStartsWith(sha);
        }

        String message = getFilterAsString(request, "message");
        if (message != null) {
            criteriaBuilder.messageContains(message);
        } else {
            String searchQuery = getFilterAsString(request, "searchQuery");
            if (searchQuery != null) {
                criteriaBuilder.messageContains(searchQuery);
            }
        }

        Set<String> commitShas = extractSetFromFilter(request, "ids");
        if (CollectionUtils.isNotEmpty(commitShas)) {
            criteriaBuilder.commitShas(commitShas);
        }

        Set<String> authorEmails = extractAuthorEmails(request);
        if (CollectionUtils.isNotEmpty(authorEmails)) {
            criteriaBuilder.authorEmails(authorEmails);
        }
        return criteriaBuilder.build();
    }

    protected CommitFilterCriteria buildCommitCriteriaWithoutDate(WidgetRequest request) {
        CommitFilterCriteria.CommitFilterCriteriaBuilder criteriaBuilder = CommitFilterCriteria.builder()
                .developmentAnalysisId(request.getAnalysisId());
        Set<String> authorEmails = extractAuthorEmails(request);
        if (CollectionUtils.isNotEmpty(authorEmails)) {
            criteriaBuilder.authorEmails(authorEmails);
        }
        return criteriaBuilder.build();
    }

    /**
     * Extracts author emails from filters (supports both 'authorEmails' and 'author_emails' keys).
     */
    private Set<String> extractAuthorEmails(WidgetRequest request) {
        Set<String> emails = extractSetFromFilter(request, "authorEmails");
        if (emails.isEmpty()) {
            emails = extractSetFromFilter(request, "author_emails");
        }
        return emails.stream()
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
    }

    protected List<PullRequest> fetchPullRequests(WidgetRequest request) {
        DevelopmentAnalysis analysis = analysisRepository.findById(request.getAnalysisId())
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + request.getAnalysisId()));

        if (!hasDateRange(request)) {
            log.warn("Date range is missing in fetchPullRequests for analysis: {}", request.getAnalysisId());
            return List.of();
        }
        Instant start = toStartOfDayUtc(request.getDateRange().getStartDate());
        Instant end = toEndOfDayUtc(request.getDateRange().getEndDate());

        PullRequestFilterCriteria.PullRequestFilterCriteriaBuilder builder = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .createdAtFrom(start)
                .createdAtTo(end);

        String repoFullName = analysis.getRepositoryFullName();
        String selectionMode = analysis.getSelectionMode();

        if ("SINGLE_REPO".equals(selectionMode) && StringUtils.isNotEmpty(repoFullName)) {
            builder.targetRepoFullName(repoFullName);
        } else if ("FILTER_BY_ORG".equals(selectionMode) && repoFullName != null && repoFullName.endsWith("/*")) {
            String prefix = repoFullName.substring(0, repoFullName.length() - 2);
            builder.targetRepoFullNamePrefix(prefix);
        }

        PullRequestFilterCriteria criteria = builder.build();
        return pullRequestRepository.find(criteria, org.springframework.data.domain.Pageable.unpaged()).getContent();
    }
}
