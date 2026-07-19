package com.bemacro.git.application.service.widget.commits;

import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.application.port.output.PullRequestRepository;
import com.bemacro.git.application.service.DevelopmentAnalysisSettingsService;
import com.bemacro.git.application.service.widget.AbstractGitWidgetProvider;
import com.bemacro.git.application.service.widget.GitWidgetType;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import com.bemacro.widget.domain.WidgetType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
public class FileHotspotRiskWidgetProvider extends AbstractGitWidgetProvider<TableWidgetData> {

    private static final int TOP_FILES_LIMIT = 20;

    public FileHotspotRiskWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.FILE_HOTSPOT_RISK;
    }

    @Override
    public TableWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);

        Map<String, FileRiskAccumulator> fileStats = buildFileStats(commits);

        List<Map<String, Object>> rows = fileStats.entrySet().stream()
                .map(entry -> {
                    FileRiskAccumulator accumulator = entry.getValue();
                    double riskScore = accumulator.calculateRiskScore();

                    Map<String, Object> row = new HashMap<>();
                    row.put("filePath", entry.getKey());
                    row.put("changeCount", accumulator.changeCount);
                    row.put("uniqueAuthors", accumulator.authors.size());
                    row.put("riskScore", Math.round(riskScore * 100.0) / 100.0);
                    row.put("lastChanged", accumulator.lastChanged);
                    return row;
                })
                .sorted(Comparator.<Map<String, Object>, Double>comparing(
                        row -> (Double) row.get("riskScore")).reversed())
                .limit(TOP_FILES_LIMIT)
                .toList();

        return TableWidgetData.builder()
                .rows(rows)
                .total(rows.size())
                .columns(List.of(
                        TableWidgetData.ColumnDef.builder()
                                .key("filePath").dataIndex("filePath").title("File").sorter(true).build(),
                        TableWidgetData.ColumnDef.builder()
                                .key("changeCount").dataIndex("changeCount").title("Changes").sorter(true).build(),
                        TableWidgetData.ColumnDef.builder()
                                .key("uniqueAuthors").dataIndex("uniqueAuthors").title("Authors").sorter(true).build(),
                        TableWidgetData.ColumnDef.builder()
                                .key("riskScore").dataIndex("riskScore").title("Risk Score").sorter(true).build(),
                        TableWidgetData.ColumnDef.builder()
                                .key("lastChanged").dataIndex("lastChanged").title("Last Changed").sorter(true).build()
                ))
                .build();
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        String filePathFilter = getFilterAsString(request, "filePath");

        if (StringUtils.isNotBlank(filePathFilter)) {
            commits = commits.stream()
                    .filter(commit -> CollectionUtils.isNotEmpty(commit.getFileChanges())
                            && commit.getFileChanges().stream()
                                    .anyMatch(fc -> filePathFilter.equals(fc.getFilePath())))
                    .toList();
        }

        return buildCommitDetailTable(commits, request, List.of(
                CommitColumnKey.SHORT_SHA.toColumnDef(),
                CommitColumnKey.MESSAGE.toColumnDef(),
                CommitColumnKey.AUTHOR.toColumnDef(),
                CommitColumnKey.DATE.toColumnDef(),
                CommitColumnKey.ADDITIONS.toColumnDef(),
                CommitColumnKey.DELETIONS.toColumnDef()
        ), this::commitToRow);
    }

    private Map<String, FileRiskAccumulator> buildFileStats(List<Commit> commits) {
        Map<String, FileRiskAccumulator> fileStats = new HashMap<>();

        for (Commit commit : commits) {
            if (CollectionUtils.isEmpty(commit.getFileChanges())) {
                continue;
            }
            String authorEmail = commit.getAuthor() != null ? commit.getAuthor().email() : "unknown";

            for (FileChange fileChange : commit.getFileChanges()) {
                if (StringUtils.isBlank(fileChange.getFilePath())) {
                    continue;
                }
                fileStats.computeIfAbsent(fileChange.getFilePath(), k -> new FileRiskAccumulator())
                        .record(authorEmail, commit.getAuthorDate());
            }
        }
        return fileStats;
    }

    // High changes + few owners = high risk
    private static class FileRiskAccumulator {
        int changeCount;
        Set<String> authors = new HashSet<>();
        Instant lastChanged;

        void record(String authorEmail, Instant authorDate) {
            changeCount++;
            authors.add(authorEmail);
            if (lastChanged == null || authorDate.isAfter(lastChanged)) {
                lastChanged = authorDate;
            }
        }

        double calculateRiskScore() {
            if (authors.isEmpty()) {
                return 0.0;
            }
            return (double) changeCount / authors.size();
        }
    }
}
