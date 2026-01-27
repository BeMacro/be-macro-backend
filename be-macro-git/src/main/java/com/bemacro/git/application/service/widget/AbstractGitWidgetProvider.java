package com.bemacro.git.application.service.widget;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.WidgetData;
import com.bemacro.widget.service.WidgetProvider;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
public abstract class AbstractGitWidgetProvider<T extends WidgetData> implements WidgetProvider<T, WidgetRequest> {

    protected final CommitRepository commitRepository;
    protected final PullRequestRepository pullRequestRepository;
    protected final DevelopmentAnalysisRepository analysisRepository;

    @Override
    public Class<WidgetRequest> getRequestClass() {
        return WidgetRequest.class;
    }

    protected List<Commit> fetchCommits(WidgetRequest request) {
        Instant start = request.getDateRange().getStartDate().atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant end = request.getDateRange().getEndDate().atStartOfDay(ZoneId.systemDefault()).toInstant();

        return commitRepository.findByAnalysisIdAndAuthorDateBetween(
                request.getAnalysisId(), start, end);
    }

    protected List<PullRequest> fetchPullRequests(WidgetRequest request) {
        DevelopmentAnalysis analysis = analysisRepository.findById(request.getAnalysisId())
                .orElseThrow(() -> new IllegalArgumentException("Analysis not found: " + request.getAnalysisId()));

        Instant start = request.getDateRange().getStartDate().atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = request.getDateRange().getEndDate().plusDays(1).atStartOfDay(ZoneOffset.UTC).minusNanos(1)
                .toInstant();

        UUID datasourceId = analysis.getDatasourceId();
        String repoFullName = analysis.getRepositoryFullName();
        String selectionMode = analysis.getSelectionMode();

        // If SINGLE_REPO mode and repoFullName is set, use specific filter
        if ("SINGLE_REPO".equals(selectionMode) && repoFullName != null && !repoFullName.isEmpty()) {
            return pullRequestRepository.findByDatasourceIdAndTargetRepoFullNameAndCreatedAtBetween(
                    datasourceId, repoFullName, start, end);
        }

        List<PullRequest> prs = pullRequestRepository.findByDatasourceIdAndCreatedAtBetween(datasourceId, start, end);

        if ("FILTER_BY_ORG".equals(selectionMode) && repoFullName != null && repoFullName.endsWith("/*")) {
            String prefix = repoFullName.substring(0, repoFullName.length() - 2);
            return prs.stream()
                    .filter(pr -> pr.getTargetRepoFullName() != null && pr.getTargetRepoFullName().startsWith(prefix))
                    .toList();
        }

        return prs;
    }
}
