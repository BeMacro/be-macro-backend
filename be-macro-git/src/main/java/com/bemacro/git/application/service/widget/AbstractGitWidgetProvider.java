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
import com.bemacro.widget.domain.valueobject.SortDirection;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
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

    // ==================== Detail Table Helpers ====================

    /**
     * Helper to create a sortable column definition.
     */
    protected ColumnDef col(String key, String title) {
        return ColumnDef.builder()
                .key(key)
                .dataIndex(key)
                .title(title)
                .sorter(true)
                .build();
    }

    /**
     * Converts a commit to a standard row map for detail tables.
     */
    protected Map<String, Object> commitToRow(Commit commit) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("sha", commit.getId().value());
        row.put("shortSha", commit.shortSha());
        row.put("message", commit.getMessage());
        row.put("author", commit.getAuthor().name());
        row.put("authorDate", commit.getAuthorDate());
        row.put("additions", commit.getComputedTotalAdditions());
        row.put("deletions", commit.getComputedTotalDeletions());
        row.put("filesChanged", commit.getComputedFilesChanged());
        row.put("webUrl", commit.getWebUrl());
        return row;
    }

    /**
     * Converts a pull request to a standard row map for detail tables.
     */
    protected Map<String, Object> prToRow(PullRequest pr) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", pr.getId());
        row.put("number", pr.getNumber());
        row.put("title", pr.getTitle());
        row.put("author", pr.getAuthor() != null ? pr.getAuthor().name() : null);
        row.put("state", pr.getState() != null ? pr.getState().name() : null);
        row.put("createdAt", pr.getCreatedAt());
        row.put("mergedAt", pr.getMergedAt());
        row.put("webUrl", pr.getWebUrl());
        return row;
    }

    /**
     * Builds a detail table from commits with filtering, sorting and pagination applied.
     */
    protected TableWidgetData buildCommitDetailTable(
            List<Commit> commits,
            WidgetRequest request,
            List<ColumnDef> columns,
            Function<Commit, Map<String, Object>> rowMapper) {

        commits = applyCommitSearch(commits, request);
        commits = applySortingToCommits(commits, request);
        int total = commits.size();
        commits = applyPagination(commits, request.getPage());

        List<Map<String, Object>> rows = commits.stream()
                .map(rowMapper)
                .collect(Collectors.toList());

        return TableWidgetData.builder()
                .rows(rows)
                .total(total)
                .columns(columns)
                .build();
    }

    /**
     * Builds a detail table from pull requests with filtering, sorting and pagination applied.
     */
    protected TableWidgetData buildPrDetailTable(
            List<PullRequest> prs,
            WidgetRequest request,
            List<ColumnDef> columns,
            Function<PullRequest, Map<String, Object>> rowMapper) {

        prs = applyPrSearch(prs, request);
        prs = applySortingToPrs(prs, request);
        int total = prs.size();
        prs = applyPagination(prs, request.getPage());

        List<Map<String, Object>> rows = prs.stream()
                .map(rowMapper)
                .collect(Collectors.toList());

        return TableWidgetData.builder()
                .rows(rows)
                .total(total)
                .columns(columns)
                .build();
    }

    // ==================== Detail Search Helpers ====================

    private List<Commit> applyCommitSearch(List<Commit> commits, WidgetRequest request) {
        String query = getFilterAsString(request, "detailSearch");
        if (query == null) return commits;
        String q = query.toLowerCase();
        return commits.stream()
                .filter(c ->
                        (c.getMessage() != null && c.getMessage().toLowerCase().contains(q)) ||
                        (c.getAuthor() != null && c.getAuthor().name() != null && c.getAuthor().name().toLowerCase().contains(q)) ||
                        (c.getId() != null && c.getId().value().toLowerCase().startsWith(q))
                )
                .collect(Collectors.toList());
    }

    private List<PullRequest> applyPrSearch(List<PullRequest> prs, WidgetRequest request) {
        String query = getFilterAsString(request, "detailSearch");
        if (query == null) return prs;
        String q = query.toLowerCase();
        return prs.stream()
                .filter(pr ->
                        (pr.getTitle() != null && pr.getTitle().toLowerCase().contains(q)) ||
                        (pr.getAuthor() != null && pr.getAuthor().name() != null && pr.getAuthor().name().toLowerCase().contains(q)) ||
                        String.valueOf(pr.getNumber()).contains(q)
                )
                .collect(Collectors.toList());
    }

    // ==================== Sorting Helpers ====================

    private List<Commit> applySortingToCommits(List<Commit> commits, WidgetRequest request) {
        if (commits == null || commits.isEmpty()) return commits;
        if (request.getSort() == null || StringUtils.isBlank(request.getSort().getField())) {
            return commits.stream()
                    .sorted(Comparator.comparing(Commit::getAuthorDate, Comparator.nullsLast(Comparator.reverseOrder())))
                    .collect(Collectors.toList());
        }
        String field = request.getSort().getField();
        boolean asc = SortDirection.ASC == request.getSort().getDirection();
        Comparator<Commit> comparator = getCommitComparator(field);
        if (!asc) comparator = comparator.reversed();
        return commits.stream().sorted(comparator).collect(Collectors.toList());
    }

    private Comparator<Commit> getCommitComparator(String field) {
        return switch (field.toLowerCase()) {
            case "sha", "shortsha" -> Comparator.comparing(c -> c.getId().value(), Comparator.nullsLast(String::compareToIgnoreCase));
            case "message" -> Comparator.comparing(Commit::getMessage, Comparator.nullsLast(String::compareToIgnoreCase));
            case "author" -> Comparator.comparing(c -> c.getAuthor().name(), Comparator.nullsLast(String::compareToIgnoreCase));
            case "additions" -> Comparator.comparing(Commit::getComputedTotalAdditions, Comparator.nullsLast(Integer::compareTo));
            case "deletions" -> Comparator.comparing(Commit::getComputedTotalDeletions, Comparator.nullsLast(Integer::compareTo));
            case "fileschanged" -> Comparator.comparing(Commit::getComputedFilesChanged, Comparator.nullsLast(Integer::compareTo));
            default -> Comparator.comparing(Commit::getAuthorDate, Comparator.nullsLast(Comparator.reverseOrder()));
        };
    }

    private List<PullRequest> applySortingToPrs(List<PullRequest> prs, WidgetRequest request) {
        if (prs == null || prs.isEmpty()) return prs;
        if (request.getSort() == null || StringUtils.isBlank(request.getSort().getField())) {
            return prs.stream()
                    .sorted(Comparator.comparing(PullRequest::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                    .collect(Collectors.toList());
        }
        String field = request.getSort().getField();
        boolean asc = SortDirection.ASC == request.getSort().getDirection();
        Comparator<PullRequest> comparator = getPrComparator(field);
        if (!asc) comparator = comparator.reversed();
        return prs.stream().sorted(comparator).collect(Collectors.toList());
    }

    private Comparator<PullRequest> getPrComparator(String field) {
        return switch (field.toLowerCase()) {
            case "number" -> Comparator.comparing(PullRequest::getNumber, Comparator.nullsLast(Integer::compareTo));
            case "title" -> Comparator.comparing(PullRequest::getTitle, Comparator.nullsLast(String::compareToIgnoreCase));
            case "author" -> Comparator.comparing(pr -> pr.getAuthor() != null ? pr.getAuthor().name() : null, Comparator.nullsLast(String::compareToIgnoreCase));
            case "state" -> Comparator.comparing(pr -> pr.getState() != null ? pr.getState().name() : null, Comparator.nullsLast(String::compareToIgnoreCase));
            case "mergedat" -> Comparator.comparing(PullRequest::getMergedAt, Comparator.nullsLast(Instant::compareTo));
            default -> Comparator.comparing(PullRequest::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
        };
    }
}
