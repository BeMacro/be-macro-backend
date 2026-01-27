package com.bemacro.git.application.service.widget.commits;

import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.EffectiveSettingsService;
import com.bemacro.git.application.service.ConfigHashService;
import com.bemacro.git.application.service.WorkTypeCalculator;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.metrics.ComputedCommitMetrics;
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
public class SummaryScorecardWidgetProvider extends AbstractGitWidgetProvider<ScorecardWidgetData> {

    private final WorkTypeCalculator workTypeCalculator;
    private final EffectiveSettingsService effectiveSettingsService;
    private final ConfigHashService configHashService;

    public SummaryScorecardWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            WorkTypeCalculator workTypeCalculator,
            EffectiveSettingsService effectiveSettingsService,
            ConfigHashService configHashService) {
        super(commitRepository, pullRequestRepository, analysisRepository);
        this.workTypeCalculator = workTypeCalculator;
        this.effectiveSettingsService = effectiveSettingsService;
        this.configHashService = configHashService;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_SUMMARY_SCORECARD;
    }

    @Override
    public ScorecardWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(request.getAnalysisId());
        String configHash = configHashService.calculateHash(settings);

        double totalImpactScore = 0;

        for (Commit commit : commits) {
            ComputedCommitMetrics metrics;
            if (commit.needsMetricRecalculation(configHash)) {
                metrics = workTypeCalculator.calculateForCommit(commit, settings, configHash);
            } else {
                metrics = commit.getComputedMetrics();
            }

            if (metrics != null) {
                totalImpactScore += metrics.contributionScore();
            }
        }

        ComparisonValue comparison = ComparisonValue.builder()
                .current(totalImpactScore)
                .previous(0.0)
                .changePercentage(0.0)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix(" pts")
                .description("Total Impact Score generated in this period")
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .title(GitWidgetType.GIT_SUMMARY_SCORECARD.getTitle())
                .description(GitWidgetType.GIT_SUMMARY_SCORECARD.getDescription())
                .build();
    }
}
