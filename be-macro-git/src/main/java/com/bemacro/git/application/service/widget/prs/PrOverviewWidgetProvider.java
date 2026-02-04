package com.bemacro.git.application.service.widget.prs;

import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.EffectiveSettingsService;
import com.bemacro.git.domain.entity.PullRequest;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.integration.core.model.PullRequestState;
import com.bemacro.widget.domain.TrendDirection;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.ComparisonValue;
import com.bemacro.widget.model.response.ScorecardWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class PrOverviewWidgetProvider extends AbstractGitWidgetProvider<ScorecardWidgetData> {

    public PrOverviewWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            EffectiveSettingsService effectiveSettingsService) {
        super(commitRepository, pullRequestRepository, analysisRepository, effectiveSettingsService);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_PR_OVERVIEW;
    }

    @Override
    public ScorecardWidgetData getData(WidgetRequest request) {
        List<PullRequest> prs = fetchPullRequests(request);

        long mergedCount = prs.stream()
                .filter(pr -> pr.getState() == PullRequestState.MERGED)
                .count();

        // TODO: Comparison with previous period would require fetching previous data
        // For now, returning current value.

        ComparisonValue comparison = ComparisonValue.builder()
                .current((double) mergedCount)
                .previous(0.0)
                .changePercentage(0.0)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix(" PRs")
                .description("Total Merged Pull Requests")
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .title(GitWidgetType.GIT_PR_OVERVIEW.getTitle())
                .description(GitWidgetType.GIT_PR_OVERVIEW.getDescription())
                .build();
    }
}
