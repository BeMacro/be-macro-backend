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
import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;
import com.bemacro.git.domain.valueobject.constants.PullRequestColumnKey;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import com.bemacro.widget.domain.ColumnKey;
import com.bemacro.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Base class for Git-based widgets.
 */
@Slf4j
public abstract class AbstractGitWidgetProvider<T extends WidgetData>
        extends BaseWidgetProvider<T, WidgetRequest> {

    protected final CommitRepository commitRepository;
    protected final PullRequestRepository pullRequestRepository;
    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final DevelopmentAnalysisSettingsService settingsService;

    protected AbstractGitWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService settingsService) {
        this.commitRepository = commitRepository;
        this.pullRequestRepository = pullRequestRepository;
        this.analysisRepository = analysisRepository;
        this.settingsService = settingsService;
    }

    // ==================== Common Data Fetching ====================

    @Override
    public Class<WidgetRequest> getRequestClass() {
        return WidgetRequest.class;
    }

    protected List<Commit> fetchCommits(WidgetRequest request) {
        return fetchCommits(
                request.getAnalysisId(),
                request.getDateRange().getStartDate().atStartOfDay().toInstant(java.time.ZoneOffset.UTC),
                request.getDateRange().getEndDate().atTime(23, 59, 59).toInstant(java.time.ZoneOffset.UTC));
    }

    protected List<PullRequest> fetchPullRequests(WidgetRequest request) {
        return fetchPullRequests(
                request.getAnalysisId(),
                request.getDateRange().getStartDate().atStartOfDay().toInstant(java.time.ZoneOffset.UTC),
                request.getDateRange().getEndDate().atTime(23, 59, 59).toInstant(java.time.ZoneOffset.UTC));
    }

    protected DevelopmentAnalysisSettingsSnapshot getSettings(WidgetRequest request) {
        return settingsService.getSettings(request.getAnalysisId());
    }

    protected List<Commit> fetchCommits(UUID analysisId, Instant from, Instant to) {
        CommitFilterCriteria criteria = CommitFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .authorDateFrom(from)
                .authorDateTo(to)
                .build();
        return commitRepository.find(criteria, org.springframework.data.domain.Pageable.unpaged()).getContent();
    }

    protected List<PullRequest> fetchPullRequests(UUID analysisId, Instant from, Instant to) {
        PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .createdAtFrom(from)
                .createdAtTo(to)
                .build();
        return pullRequestRepository.find(criteria, org.springframework.data.domain.Pageable.unpaged()).getContent();
    }

    /**
     * Calculates the contribution score based on work type breakdown and settings
     * multipliers.
     */
    protected double calculateContributionScore(WorkTypeBreakdown breakdown,
            DevelopmentAnalysisSettingsSnapshot settings) {
        if (breakdown == null || settings == null) {
            return 0;
        }
        return (breakdown.newWorkLines() * settings.newWorkMultiplier())
                + (breakdown.refactorLines() * settings.refactorMultiplier())
                + (breakdown.churnLines() * settings.churnMultiplier())
                + (breakdown.helpOthersLines() * settings.helpOthersMultiplier());
    }

    // ==================== Mapping Helpers = [] ====================

    protected Map<String, Object> commitToRow(Commit commit) {
        Map<String, Object> row = new HashMap<>();
        row.put(CommitColumnKey.ID.getKey(), commit.getId().value());
        row.put(CommitColumnKey.SHORT_SHA.getKey(), commit.getId().shortSha());
        row.put(CommitColumnKey.MESSAGE.getKey(), commit.getMessage());
        row.put(CommitColumnKey.AUTHOR.getKey(), commit.getAuthor() != null ? commit.getAuthor().name() : null);
        row.put(CommitColumnKey.DATE.getKey(), commit.getAuthorDate());
        row.put(CommitColumnKey.FILES.getKey(), commit.fileCount());
        return row;
    }

    protected Map<String, Object> prToRow(PullRequest pr) {
        Map<String, Object> row = new HashMap<>();
        row.put(PullRequestColumnKey.NUMBER.getKey(), pr.getNumber());
        row.put(PullRequestColumnKey.TITLE.getKey(), pr.getTitle());
        row.put(PullRequestColumnKey.AUTHOR.getKey(), pr.getAuthor() != null ? pr.getAuthor().name() : null);
        row.put(PullRequestColumnKey.STATE.getKey(), pr.getState());
        row.put(PullRequestColumnKey.CREATED_AT.getKey(), pr.getCreatedAt());
        row.put(PullRequestColumnKey.MERGED_AT.getKey(), pr.getMergedAt());
        row.put(PullRequestColumnKey.WEB_URL.getKey(), pr.getWebUrl());
        return row;
    }

    // ==================== Detail Table Helpers ====================

    /**
     * Builds a detail table from commits using a list of column keys.
     */
    protected TableWidgetData buildCommitDetailTableByKeys(
            List<Commit> commits,
            WidgetRequest request,
            List<? extends ColumnKey> columnKeys,
            Function<Commit, Map<String, Object>> rowMapper) {
        List<ColumnDef> columns = columnKeys.stream().map(ColumnKey::toColumnDef).toList();
        return buildCommitDetailTable(commits, request, columns, rowMapper);
    }

    /**
     * Builds a detail table from pull requests using a list of column keys.
     */
    protected TableWidgetData buildPrDetailTableByKeys(
            List<PullRequest> prs,
            WidgetRequest request,
            List<? extends ColumnKey> columnKeys,
            Function<PullRequest, Map<String, Object>> rowMapper) {
        List<ColumnDef> columns = columnKeys.stream().map(ColumnKey::toColumnDef).toList();
        return buildPrDetailTable(prs, request, columns, rowMapper);
    }

    /**
     * Builds a detail table from commits with filtering, sorting and pagination
     * applied.
     */
    protected TableWidgetData buildCommitDetailTable(
            List<Commit> commits,
            WidgetRequest request,
            List<ColumnDef> columns,
            Function<Commit, Map<String, Object>> rowMapper) {

        commits = applyCommitSearch(commits, request);
        return buildDetailTable(commits, request, columns,
                Comparator.comparing(Commit::getAuthorDate, Comparator.nullsLast(Comparator.reverseOrder())),
                this::getCommitComparator,
                rowMapper);
    }

    /**
     * Builds a detail table from pull requests with filtering, sorting and
     * pagination applied.
     */
    protected TableWidgetData buildPrDetailTable(
            List<PullRequest> prs,
            WidgetRequest request,
            List<ColumnDef> columns,
            Function<PullRequest, Map<String, Object>> rowMapper) {

        prs = applyPrSearch(prs, request);
        return buildDetailTable(prs, request, columns,
                Comparator.comparing(PullRequest::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())),
                this::getPrComparator,
                rowMapper);
    }

    // ==================== Detail Search Helpers ====================

    private List<Commit> applyCommitSearch(List<Commit> commits, WidgetRequest request) {
        String query = getFilterAsString(request, "query");
        if (StringUtils.isBlank(query))
            return commits;
        String lowerQuery = query.toLowerCase();
        return commits.stream()
                .filter(c -> c.getMessage().toLowerCase().contains(lowerQuery) ||
                        (c.getAuthor() != null && c.getAuthor().name() != null
                                && c.getAuthor().name().toLowerCase().contains(lowerQuery))
                        ||
                        c.getId().value().toLowerCase().contains(lowerQuery))
                .toList();
    }

    private List<PullRequest> applyPrSearch(List<PullRequest> prs, WidgetRequest request) {
        String query = getFilterAsString(request, "query");
        if (StringUtils.isBlank(query))
            return prs;
        String lowerQuery = query.toLowerCase();
        return prs.stream()
                .filter(p -> p.getTitle().toLowerCase().contains(lowerQuery) ||
                        (p.getAuthor() != null && p.getAuthor().name() != null
                                && p.getAuthor().name().toLowerCase().contains(lowerQuery))
                        ||
                        String.valueOf(p.getNumber()).contains(lowerQuery))
                .toList();
    }

    // ==================== Sorting Helpers ====================

    private Comparator<Commit> getCommitComparator(String field) {
        return switch (field.toLowerCase()) {
            case "sha", "shortsha" ->
                Comparator.comparing(c -> c.getId().value(), Comparator.nullsLast(String::compareToIgnoreCase));
            case "author" ->
                Comparator.comparing(c -> c.getAuthor() != null ? c.getAuthor().name() : "",
                        Comparator.nullsLast(String::compareToIgnoreCase));
            case "message" ->
                Comparator.comparing(Commit::getMessage, Comparator.nullsLast(String::compareToIgnoreCase));
            default -> Comparator.comparing(Commit::getAuthorDate, Comparator.nullsLast(Comparator.reverseOrder()));
        };
    }

    private Comparator<PullRequest> getPrComparator(String field) {
        return switch (field.toLowerCase()) {
            case "number" -> Comparator.comparing(PullRequest::getNumber, Comparator.nullsLast(Integer::compareTo));
            case "title" ->
                Comparator.comparing(PullRequest::getTitle, Comparator.nullsLast(String::compareToIgnoreCase));
            case "author" ->
                Comparator.comparing(p -> p.getAuthor() != null ? p.getAuthor().name() : "",
                        Comparator.nullsLast(String::compareToIgnoreCase));
            case "state" -> Comparator.comparing(pr -> pr.getState() != null ? pr.getState().name() : "",
                    Comparator.nullsLast(String::compareToIgnoreCase));
            case "mergedat" -> Comparator.comparing(PullRequest::getMergedAt, Comparator.nullsLast(Instant::compareTo));
            default -> Comparator.comparing(PullRequest::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
        };
    }
}
