package com.bemacro.git.application.service.widget.commits;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.application.service.CommitMetricsCalculator.GitWorkTypeMetrics;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;
import com.bemacro.widget.application.dto.request.DateRange;
import com.bemacro.widget.application.dto.request.SortCriteria;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.domain.valueobject.SortDirection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.CommitMetricsCalculator;

import java.util.*;

/**
 * Provider for Commit List widget.
 */
@Component
public class CommitListWidgetProvider extends AbstractGitWidgetProvider<TableWidgetData> {

    private final CommitMetricsCalculator commitMetricsCalculator;

    private static final String SORT_FIELD_CONTRIBUTION_SCORE = "contributionScore";

    public CommitListWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            CommitMetricsCalculator commitMetricsCalculator,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
        this.commitMetricsCalculator = commitMetricsCalculator;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_COMMIT_LIST;
    }

    @Override
    public Class<WidgetRequest> getRequestClass() {
        return WidgetRequest.class;
    }

    @Override
    public TableWidgetData getData(WidgetRequest request) {
        validateRequest(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);
        List<Commit> commits = fetchCommits(request);

        // Apply filtering by work type if present
        String workTypeFilter = getFilterAsString(request, "workType");
        if (workTypeFilter != null) {
            commits = commits.stream()
                    .filter(c -> {
                        GitWorkTypeMetrics m = commitMetricsCalculator.calculate(c, settings);
                        return m.toWorkTypeBreakdown().dominantWorkType().name().equalsIgnoreCase(workTypeFilter);
                    })
                    .toList();
        }

        return buildCommitDetailTable(commits, request, getColumns(), commit -> commitToRow(commit, settings));
    }

    @Override
    protected List<Commit> fetchCommits(WidgetRequest request) {
        DateRange range = getEffectiveDateRange(request, 30);
        return fetchCommits(request.getAnalysisId(), toStartOfDayUtc(range.getStartDate()),
                toEndOfDayUtc(range.getEndDate()));
    }

    private Map<String, Object> commitToRow(Commit commit, DevelopmentAnalysisSettingsSnapshot settings) {
        Map<String, Object> row = new HashMap<>();
        row.put(CommitColumnKey.ID.getKey(), commit.getId().value());
        row.put(CommitColumnKey.SHORT_SHA.getKey(), commit.getId().shortSha());
        row.put(CommitColumnKey.MESSAGE.getKey(), commit.getMessage());
        row.put(CommitColumnKey.AUTHOR.getKey(), commit.getAuthor() != null ? commit.getAuthor().name() : null);
        row.put(CommitColumnKey.DATE.getKey(), commit.getAuthorDate());
        row.put(CommitColumnKey.FILES.getKey(), commit.fileCount());

        GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);
        WorkTypeBreakdown breakdown = metrics.toWorkTypeBreakdown();
        double score = calculateContributionScore(breakdown, settings);

        row.put(CommitColumnKey.IMPACT_SCORE.getKey(), score);
        row.put(CommitColumnKey.ADDITIONS.getKey(), metrics.linesAdded());
        row.put(CommitColumnKey.DELETIONS.getKey(), metrics.linesDeleted());
        row.put(CommitColumnKey.WORK_TYPE.getKey(), breakdown.dominantWorkType().getLabel());

        // Detailed metrics
        row.put(CommitColumnKey.REFACTOR.getKey(), breakdown.refactorLines());
        row.put(CommitColumnKey.HELP.getKey(), breakdown.helpOthersLines());
        row.put(CommitColumnKey.CHURN.getKey(), breakdown.churnLines());
        row.put(CommitColumnKey.OTHER.getKey(), breakdown.newWorkLines());
        row.put(CommitColumnKey.NET.getKey(), metrics.linesAdded() - metrics.linesDeleted());

        return row;
    }

    private List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                CommitColumnKey.SHORT_SHA.toColumnDef(),
                CommitColumnKey.MESSAGE.toColumnDef(),
                CommitColumnKey.AUTHOR.toColumnDef(),
                CommitColumnKey.DATE.toColumnDef(),
                CommitColumnKey.IMPACT_SCORE.toColumnDef(),
                CommitColumnKey.FILES.toColumnDef(),
                CommitColumnKey.REFACTOR.toColumnDef(),
                CommitColumnKey.HELP.toColumnDef(),
                CommitColumnKey.CHURN.toColumnDef(),
                CommitColumnKey.OTHER.toColumnDef(),
                CommitColumnKey.ADDITIONS.toColumnDef(),
                CommitColumnKey.DELETIONS.toColumnDef(),
                CommitColumnKey.NET.toColumnDef(),
                CommitColumnKey.WORK_TYPE.toColumnDef());
    }
}
