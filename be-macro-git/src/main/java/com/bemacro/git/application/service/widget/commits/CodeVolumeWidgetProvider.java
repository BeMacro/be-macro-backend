package com.bemacro.git.application.service.widget.commits;

import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.EffectiveSettingsService;
import com.bemacro.git.application.service.ConfigHashService;
import com.bemacro.git.application.service.WorkTypeCalculator;
import com.bemacro.git.application.service.widget.constants.ChartDataField;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.EffectiveAnalysisSettings;
import com.bemacro.git.domain.valueobject.metrics.ComputedCommitMetrics;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.model.request.WidgetRequest;
import com.bemacro.widget.model.response.ChartWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class CodeVolumeWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private static final String LABEL_ADDITIONS = "Additions";
    private static final String LABEL_DELETIONS = "Deletions";
    private static final String ALIAS_LINES = "Lines";

    private final WorkTypeCalculator workTypeCalculator;
    private final EffectiveSettingsService effectiveSettingsService;
    private final ConfigHashService configHashService;

    public CodeVolumeWidgetProvider(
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
        return GitWidgetType.GIT_CODE_VOLUME;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        EffectiveAnalysisSettings settings = effectiveSettingsService.getEffectiveSettings(request.getAnalysisId());
        String configHash = configHashService.calculateHash(settings);

        List<Map<String, Object>> data = new ArrayList<>();

        for (Commit commit : commits) {
            ComputedCommitMetrics metrics;
            if (commit.needsMetricRecalculation(configHash)) {
                metrics = workTypeCalculator.calculateForCommit(commit, settings, configHash);
            } else {
                metrics = commit.getComputedMetrics();
            }

            if (metrics == null)
                continue;

            // Additions
            if (metrics.totalAdditions() > 0) {
                Map<String, Object> added = new HashMap<>();
                added.put(ChartDataField.DATE.getKey(), commit.getAuthorDate().toString());
                added.put(ChartDataField.TYPE.getKey(), LABEL_ADDITIONS);
                added.put(ChartDataField.VALUE.getKey(), metrics.totalAdditions());
                data.add(added);
            }

            // Deletions
            if (metrics.totalDeletions() > 0) {
                Map<String, Object> deleted = new HashMap<>();
                deleted.put(ChartDataField.DATE.getKey(), commit.getAuthorDate().toString());
                deleted.put(ChartDataField.TYPE.getKey(), LABEL_DELETIONS);
                deleted.put(ChartDataField.VALUE.getKey(), metrics.totalDeletions());
                data.add(deleted);
            }
        }

        return ChartWidgetData.builder()
                .data(data)
                .xField(ChartDataField.DATE.getKey())
                .yField(ChartDataField.VALUE.getKey())
                .seriesField(ChartDataField.TYPE.getKey())
                .meta(Map.of(ChartDataField.VALUE.getKey(), Map.of("alias", ALIAS_LINES)))
                .build();
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .title(GitWidgetType.GIT_CODE_VOLUME.getTitle())
                .description(GitWidgetType.GIT_CODE_VOLUME.getDescription())
                .build();
    }
}
