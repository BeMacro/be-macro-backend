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
import com.bemacro.widget.service.WidgetProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@RequiredArgsConstructor
public abstract class AbstractGitWidgetProvider<T extends WidgetData> implements WidgetProvider<T, WidgetRequest> {

    protected final CommitRepository commitRepository;
    protected final PullRequestRepository pullRequestRepository;
    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final DevelopmentAnalysisSettingsService developmentAnalysisSettingsService;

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

        boolean hasIdsFilter = request.getFilters() != null && request.getFilters().get("ids") != null;
        if (CollectionUtils.isEmpty(content) && !hasIdsFilter && request.getDateRange() != null
                && request.getDateRange().getStartDate() != null && request.getDateRange().getEndDate() != null) {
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

        if (request.getDateRange() != null && request.getDateRange().getStartDate() != null
                && request.getDateRange().getEndDate() != null) {
            Instant start = request.getDateRange().getStartDate().atStartOfDay(ZoneId.systemDefault()).toInstant();
            Instant end = request.getDateRange().getEndDate().plusDays(1).atStartOfDay(ZoneId.systemDefault())
                    .toInstant().minusNanos(1);
            criteriaBuilder.authorDateFrom(start).authorDateTo(end);
        }

        if (request.getFilters() != null) {
            Object sha = request.getFilters().get("sha");
            if (sha != null && !sha.toString().isBlank()) {
                criteriaBuilder.commitShaStartsWith(sha.toString().trim());
            }

            Object message = request.getFilters().get("message");
            if (message != null && !message.toString().isBlank()) {
                criteriaBuilder.messageContains(message.toString().trim());
            }

            Object query = request.getFilters().get("searchQuery");
            if (query != null && !query.toString().isBlank() && (message == null || message.toString().isBlank())) {
                criteriaBuilder.messageContains(query.toString().trim());
            }

            Set<String> commitShas = commitIdsFromFilters(request.getFilters());
            if (CollectionUtils.isNotEmpty(commitShas)) {
                criteriaBuilder.commitShas(commitShas);
            }
        }

        Set<String> authorEmails = authorEmailsFromFilters(request);
        if (CollectionUtils.isNotEmpty(authorEmails)) {
            criteriaBuilder.authorEmails(authorEmails);
        }
        return criteriaBuilder.build();
    }

    protected CommitFilterCriteria buildCommitCriteriaWithoutDate(WidgetRequest request) {
        CommitFilterCriteria.CommitFilterCriteriaBuilder criteriaBuilder = CommitFilterCriteria.builder()
                .developmentAnalysisId(request.getAnalysisId());
        Set<String> authorEmails = authorEmailsFromFilters(request);
        if (CollectionUtils.isNotEmpty(authorEmails)) {
            criteriaBuilder.authorEmails(authorEmails);
        }
        return criteriaBuilder.build();
    }

    private static Set<String> commitIdsFromFilters(java.util.Map<String, Object> filters) {
        if (filters == null) {
            return Set.of();
        }
        Object value = filters.get("ids");
        if (value == null || StringUtils.isBlank(value.toString())) {
            return Set.of();
        }
        if (value instanceof List<?> list) {
            return list.stream()
                    .map(Object::toString)
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toSet());
        }
        return java.util.Arrays.stream(value.toString().split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    private static Set<String> authorEmailsFromFilters(WidgetRequest request) {
        if (request.getFilters() == null) {
            return Set.of();
        }
        Object value = request.getFilters().get("authorEmails");
        if (value == null) {
            value = request.getFilters().get("author_emails");
        }
        if (value == null) {
            return Set.of();
        }
        if (value instanceof Collection<?> col) {
            return col.stream()
                    .filter(e -> e != null && !e.toString().isBlank())
                    .map(e -> e.toString().trim().toLowerCase())
                    .collect(Collectors.toSet());
        }
        return Stream.of(value.toString().trim())
                .filter(s -> !s.isBlank())
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
    }

    protected List<PullRequest> fetchPullRequests(WidgetRequest request) {
        DevelopmentAnalysis analysis = analysisRepository.findById(request.getAnalysisId())
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + request.getAnalysisId()));

        if (request.getDateRange() == null || request.getDateRange().getStartDate() == null
                || request.getDateRange().getEndDate() == null) {
            log.warn("Date range is missing in fetchPullRequests for analysis: {}", request.getAnalysisId());
            return List.of();
        }
        Instant start = request.getDateRange().getStartDate().atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = request.getDateRange().getEndDate().plusDays(1).atStartOfDay(ZoneOffset.UTC).minusNanos(1)
                .toInstant();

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
