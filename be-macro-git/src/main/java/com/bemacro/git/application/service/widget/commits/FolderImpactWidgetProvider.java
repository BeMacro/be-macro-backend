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
import com.bemacro.widget.domain.WidgetType;
import com.bemacro.widget.application.dto.request.WidgetRequest;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import com.bemacro.git.domain.valueobject.constants.CommitColumnKey;
import com.bemacro.git.domain.valueobject.constants.PrColumnKey;

/**
 * Widget: folder impact (most affected areas).
 * Aggregates commits by top-level folder from file paths and returns commit count + lines changed per folder.
 */
@Slf4j
@Component
public class FolderImpactWidgetProvider extends AbstractGitWidgetProvider<TableWidgetData> {

    public FolderImpactWidgetProvider(
            CommitRepository commitRepository,
            PullRequestRepository pullRequestRepository,
            DevelopmentAnalysisRepository analysisRepository,
            DevelopmentAnalysisSettingsService developmentAnalysisSettingsService,
            StatisticsCalculator stats) {
        super(commitRepository, pullRequestRepository, analysisRepository, developmentAnalysisSettingsService, stats);
    }

    @Override
    public WidgetType getType() {
        return GitWidgetType.GIT_FOLDER_IMPACT;
    }

    @Override
    public TableWidgetData getData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);
        if (commits.isEmpty()) {
            return TableWidgetData.builder()
                    .rows(List.of())
                    .total(0)
                    .columns(List.of())
                    .build();
        }

        // folder -> commit shas (distinct)
        Map<String, Set<String>> folderToCommits = new HashMap<>();
        // folder -> total lines changed (from file changed line counts)
        Map<String, Long> folderToLines = new HashMap<>();
        // folder -> author -> commit count (for top contributor)
        Map<String, Map<String, Integer>> folderToAuthorCounts = new HashMap<>();

        for (Commit commit : commits) {
            if (CollectionUtils.isEmpty(commit.getFileChanges())) {
                continue;
            }
            String author = Objects.nonNull(commit.getAuthor()) && Objects.nonNull(commit.getAuthor().name())
                    ? commit.getAuthor().name()
                    : (Objects.nonNull(commit.getAuthor()) && Objects.nonNull(commit.getAuthor().email())
                            ? commit.getAuthor().email()
                            : "unknown");

            for (FileChange fc : commit.getFileChanges()) {
                String path = fc.getFilePath();
                if (StringUtils.isBlank(path)) {
                    continue;
                }
                String folder = extractTopFolder(path);
                String sha = Objects.nonNull(commit.getId()) ? commit.getId().value() : null;
                if (Objects.nonNull(sha)) {
                    folderToCommits.computeIfAbsent(folder, k -> new HashSet<>()).add(sha);
                }
                int lineCount = Objects.nonNull(fc.getChangedLines()) ? fc.getChangedLines().size() : 0;
                folderToLines.merge(folder, (long) lineCount, Long::sum);
                folderToAuthorCounts
                        .computeIfAbsent(folder, k -> new HashMap<>())
                        .merge(author, 1, Integer::sum);
            }
        }

        long totalLines = folderToLines.values().stream().mapToLong(Long::longValue).sum();
        List<Map<String, Object>> rows = new ArrayList<>();

        List<String> sortedFolders = folderToCommits.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue().size(), a.getValue().size()))
                .map(Map.Entry::getKey)
                .limit(30)
                .toList();

        for (String folder : sortedFolders) {
            int commitCount = folderToCommits.get(folder).size();
            long lines = folderToLines.getOrDefault(folder, 0L);
            int pct = totalLines > 0 ? (int) Math.round(100.0 * lines / totalLines) : 0;
            String topContributor = folderToAuthorCounts.getOrDefault(folder, Map.of()).entrySet().stream()
                    .max(Map.Entry.<String, Integer>comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("");

            Map<String, Object> row = new HashMap<>();
            row.put("path", folder);
            row.put("commitCount", commitCount);
            row.put("linesChanged", lines);
            row.put("percentage", pct);
            row.put("topContributor", topContributor);
            rows.add(row);
        }

        return TableWidgetData.builder()
                .rows(rows)
                .total(rows.size())
                .columns(List.of(
                        TableWidgetData.ColumnDef.builder().title("Folder").dataIndex("path").key("path").sorter(false).build(),
                        TableWidgetData.ColumnDef.builder().title("Commits").dataIndex("commitCount").key("commitCount").sorter(false).build(),
                        TableWidgetData.ColumnDef.builder().title("Lines").dataIndex("linesChanged").key("linesChanged").sorter(false).build(),
                        TableWidgetData.ColumnDef.builder().title("%").dataIndex("percentage").key("percentage").sorter(false).build(),
                        TableWidgetData.ColumnDef.builder().title("Top contributor").dataIndex("topContributor").key("topContributor").sorter(false).build()
                ))
                .build();
    }

    private static String extractTopFolder(String path) {
        if (StringUtils.isBlank(path)) {
            return "/";
        }
        path = path.trim();
        int i = path.indexOf('/');
        if (i <= 0) {
            return path.isEmpty() ? "/" : path;
        }
        return path.substring(0, i);
    }

    @Override
    public boolean supportsDetail() {
        return true;
    }

    @Override
    public TableWidgetData getDetailData(WidgetRequest request) {
        List<Commit> commits = fetchCommits(request);

        return buildCommitDetailTable(commits, request, List.of(
                CommitColumnKey.SHORT_SHA.toColumnDef(), CommitColumnKey.MESSAGE.toColumnDef(), CommitColumnKey.AUTHOR.toColumnDef(),
                CommitColumnKey.DATE.toColumnDef(), CommitColumnKey.ADDITIONS.toColumnDef(),
                CommitColumnKey.DELETIONS.toColumnDef(), PrColumnKey.FILES_CHANGED.toColumnDef()
        ), this::commitToRow);
    }

}
