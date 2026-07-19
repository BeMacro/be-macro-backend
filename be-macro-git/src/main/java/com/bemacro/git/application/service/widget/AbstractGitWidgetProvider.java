package com.bemacro.git.application.service.widget;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.domain.query.PullRequestFilterCriteria;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;
import com.bemacro.git.domain.valueobject.constants.PullRequestColumnKey;
import com.bemacro.git.domain.valueobject.metrics.CycleTimeBreakdown;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.git.domain.valueobject.constants.PullRequestState;
import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData.ColumnDef;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import com.bemacro.widget.domain.ColumnKey;
import com.bemacro.common.model.PortPage;
import com.bemacro.common.model.PortPageable;
import com.bemacro.common.model.SortDirection;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Base class for Git-based widgets.
 */
@Slf4j
public abstract class AbstractGitWidgetProvider<T extends WidgetData>
        extends BaseWidgetProvider<T, WidgetRequest> {

    private static final int MAX_WIDGET_DATA_ROWS = 50_000;

    protected final CommitRepository commitRepository;
    protected final PullRequestRepository pullRequestRepository;
    protected final DevelopmentAnalysisRepository analysisRepository;
    protected final DevelopmentAnalysisSettingsService settingsService;

    protected AbstractGitWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService settingsService,
            StatisticsCalculator stats) {
        super(stats);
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
        DateRange range = getEffectiveDateRange(request, 30);
        return fetchCommits(
                request.getAnalysisId(),
                toStartOfDayUtc(range.getStartDate()),
                toEndOfDayUtc(range.getEndDate()));
    }

    protected List<PullRequest> fetchPullRequests(WidgetRequest request) {
        DateRange range = getEffectiveDateRange(request, 30);
        return fetchPullRequests(
                request.getAnalysisId(),
                toStartOfDayUtc(range.getStartDate()),
                toEndOfDayUtc(range.getEndDate()));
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
        PortPage<Commit> page = commitRepository.find(criteria,
                PortPageable.of(0, MAX_WIDGET_DATA_ROWS, "authorDate", SortDirection.ASC));
        if (page.getTotalElements() > MAX_WIDGET_DATA_ROWS) {
            log.warn("Widget data truncated: {} commits exceeded limit {} for analysis {}",
                    page.getTotalElements(), MAX_WIDGET_DATA_ROWS, analysisId);
        }
        return page.getContent();
    }

    protected List<PullRequest> fetchPullRequests(UUID analysisId, Instant from, Instant to) {
        PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .createdAtFrom(from)
                .createdAtTo(to)
                .build();
        PortPage<PullRequest> page = pullRequestRepository.find(criteria,
                PortPageable.of(0, MAX_WIDGET_DATA_ROWS, "createdAt", SortDirection.ASC));
        if (page.getTotalElements() > MAX_WIDGET_DATA_ROWS) {
            log.warn("Widget PR data truncated: {} PRs exceeded limit {} for analysis {}",
                    page.getTotalElements(), MAX_WIDGET_DATA_ROWS, analysisId);
        }
        return page.getContent();
    }

    protected List<PullRequest> fetchPullRequestsByState(
            UUID analysisId, Instant from, Instant to, PullRequestState state) {
        PullRequestFilterCriteria criteria = PullRequestFilterCriteria.builder()
                .developmentAnalysisId(analysisId)
                .createdAtFrom(from)
                .createdAtTo(to)
                .state(state.name())
                .build();
        PortPage<PullRequest> page = pullRequestRepository.find(criteria,
                PortPageable.of(0, MAX_WIDGET_DATA_ROWS, "createdAt", SortDirection.ASC));
        if (page.getTotalElements() > MAX_WIDGET_DATA_ROWS) {
            log.warn("Widget PR data truncated: {} PRs exceeded limit {} for analysis {}",
                    page.getTotalElements(), MAX_WIDGET_DATA_ROWS, analysisId);
        }
        return page.getContent();
    }

    protected List<PullRequest> fetchPullRequestsByState(WidgetRequest request, PullRequestState state) {
        DateRange range = getEffectiveDateRange(request, 30);
        return fetchPullRequestsByState(
                request.getAnalysisId(),
                toStartOfDayUtc(range.getStartDate()),
                toEndOfDayUtc(range.getEndDate()),
                state);
    }

    /**
     * Calculates the contribution score based on work type breakdown and settings
     * multipliers.
     */
    protected double calculateContributionScore(WorkTypeBreakdown breakdown,
            DevelopmentAnalysisSettingsSnapshot settings) {
        if (Objects.isNull(breakdown) || Objects.isNull(settings)) {
            return 0;
        }
        return (breakdown.newWorkLines() * settings.newWorkMultiplier())
                + (breakdown.refactorLines() * settings.refactorMultiplier())
                + (breakdown.churnLines() * settings.churnMultiplier())
                + (breakdown.helpOthersLines() * settings.helpOthersMultiplier());
    }

    // ==================== Error Handling Template ====================

    /**
     * Executes widget data building safely, returning a fallback on failure.
     * Use this instead of hand-written try-catch in every provider.
     */
    protected <R> R executeSafely(WidgetRequest request, Supplier<R> supplier, Supplier<R> fallback) {
        try {
            return supplier.get();
        } catch (Exception e) {
            log.error("Error building {} widget for analysis {}", getType().getFullType(), request.getAnalysisId(), e);
            return fallback.get();
        }
    }

    // ==================== Shared Utility Methods ====================

    protected static double roundToOneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    protected static Double roundToOneDecimal(Double value) {
        return Objects.isNull(value) ? null : Math.round(value * 10) / 10.0;
    }

    protected static java.time.LocalDate toWeekStart(java.time.Instant instant) {
        java.time.LocalDate date = instant.atZone(java.time.ZoneOffset.UTC).toLocalDate();
        return date.with(java.time.temporal.ChronoField.DAY_OF_WEEK, 1);
    }

    protected Double median(java.util.List<Double> values) {
        return values.isEmpty() ? null : stats.calculateMedian(values);
    }

    protected Double percentile(java.util.List<Double> values, double pctl) {
        return values.isEmpty() ? null : stats.calculatePercentile(values, pctl);
    }

    protected java.util.List<Double> extractCycleTimeMetric(
            java.util.List<PullRequest> prs,
            java.util.function.Function<CycleTimeBreakdown, Double> extractor) {
        return prs.stream()
                .map(pr -> pr.getComputedMetrics().cycleTimeBreakdown())
                .filter(Objects::nonNull)
                .map(extractor)
                .filter(Objects::nonNull)
                .toList();
    }

    // ==================== Mapping Helpers = [] ====================

    protected Map<String, Object> commitToRow(Commit commit) {
        Map<String, Object> row = new HashMap<>();
        row.put(CommitColumnKey.ID.getKey(), commit.getId().value());
        row.put(CommitColumnKey.SHORT_SHA.getKey(), commit.getId().shortSha());
        row.put(CommitColumnKey.MESSAGE.getKey(), commit.getMessage());
        row.put(CommitColumnKey.AUTHOR.getKey(), Objects.nonNull(commit.getAuthor()) ? commit.getAuthor().name() : null);
        row.put(CommitColumnKey.DATE.getKey(), commit.getAuthorDate());
        row.put(CommitColumnKey.FILES.getKey(), commit.fileCount());
        return row;
    }

    protected Map<String, Object> prToRow(PullRequest pr) {
        Map<String, Object> row = new HashMap<>();
        row.put(PullRequestColumnKey.NUMBER.getKey(), pr.getNumber());
        row.put(PullRequestColumnKey.TITLE.getKey(), pr.getTitle());
        row.put(PullRequestColumnKey.AUTHOR.getKey(), Objects.nonNull(pr.getAuthor()) ? pr.getAuthor().name() : null);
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
                        (Objects.nonNull(c.getAuthor()) && Objects.nonNull(c.getAuthor().name())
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
                        (Objects.nonNull(p.getAuthor()) && Objects.nonNull(p.getAuthor().name())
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
                Comparator.comparing(c -> Objects.nonNull(c.getAuthor()) ? c.getAuthor().name() : "",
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
                Comparator.comparing(p -> Objects.nonNull(p.getAuthor()) ? p.getAuthor().name() : "",
                        Comparator.nullsLast(String::compareToIgnoreCase));
            case "state" -> Comparator.comparing(pr -> Objects.nonNull(pr.getState()) ? pr.getState().name() : "",
                    Comparator.nullsLast(String::compareToIgnoreCase));
            case "mergedat" -> Comparator.comparing(PullRequest::getMergedAt, Comparator.nullsLast(Instant::compareTo));
            default -> Comparator.comparing(PullRequest::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
        };
    }
}
