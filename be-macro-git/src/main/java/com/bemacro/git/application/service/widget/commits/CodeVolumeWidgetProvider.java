package com.bemacro.git.application.service.widget.commits;

import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.CommitMetricsCalculator;
import com.bemacro.git.application.service.CommitMetricsCalculator.GitWorkTypeMetrics;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.DevelopmentAnalysisSettingsSnapshot;
import com.bemacro.git.domain.valueobject.constants.ChartDataField;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.ChartWidgetData;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class CodeVolumeWidgetProvider extends AbstractGitWidgetProvider<ChartWidgetData> {

    private static final String LABEL_ADDITIONS = "Additions";
    private static final String LABEL_DELETIONS = "Deletions";
    private static final String ALIAS_LINES = "Lines";

    private final CommitMetricsCalculator commitMetricsCalculator;

    public CodeVolumeWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            CommitMetricsCalculator commitMetricsCalculator) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService);
        this.commitMetricsCalculator = commitMetricsCalculator;
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_CODE_VOLUME;
    }

    @Override
    public ChartWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        DevelopmentAnalysisSettingsSnapshot settings = getSettings(request);

        List<Map<String, Object>> data = new ArrayList<>();

        for (Commit commit : commits) {
            GitWorkTypeMetrics metrics = commitMetricsCalculator.calculate(commit, settings);

            // Additions
            if (metrics.linesAdded() > 0) {
                Map<String, Object> added = new HashMap<>();
                added.put(ChartDataField.DATE.getKey(), commit.getAuthorDate().toString());
                added.put(ChartDataField.TYPE.getKey(), LABEL_ADDITIONS);
                added.put(ChartDataField.VALUE.getKey(), metrics.linesAdded());
                data.add(added);
            }

            // Deletions
            if (metrics.linesDeleted() > 0) {
                Map<String, Object> deleted = new HashMap<>();
                deleted.put(ChartDataField.DATE.getKey(), commit.getAuthorDate().toString());
                deleted.put(ChartDataField.TYPE.getKey(), LABEL_DELETIONS);
                deleted.put(ChartDataField.VALUE.getKey(), metrics.linesDeleted());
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
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);

        return buildCommitDetailTable(commits, request, List.of(
                col("shortSha", "SHA"), col("message", "Message"), col("author", "Author"),
                col("authorDate", "Date"), col("additions", "Additions"),
                col("deletions", "Deletions"), col("netLines", "Net Lines")
        ), commit -> {
            Map<String, Object> row = commitToRow(commit);
            int adds = commit.getComputedTotalAdditions() != null ? commit.getComputedTotalAdditions() : 0;
            int dels = commit.getComputedTotalDeletions() != null ? commit.getComputedTotalDeletions() : 0;
            row.put("netLines", adds - dels);
            return row;
        });
    }

    @Override
    public WidgetMetadata getMetadata() {
        return WidgetMetadata.builder()
                .type(getType().getFullType())
                .title(GitWidgetType.GIT_CODE_VOLUME.getTitle())
                .description(GitWidgetType.GIT_CODE_VOLUME.getDescription())
                .build();
    }
}
