package com.bemacro.git.infrastructure.adapter.bottleneck.provider.file;

import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.dto.AtomicRuleWithSelection;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.DevelopmentAnalysis;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.git.domain.query.CommitFilterCriteria;
import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckAffectedItemsProvider;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Provider for HOT_FILES bottleneck affected items.
 * Shows files that change very frequently (high churn).
 */
@Component
@RequiredArgsConstructor
public class HotFilesProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "HOT_FILES";
    private static final double DEFAULT_WARNING_THRESHOLD = 10.0; // 10 changes
    private static final double DEFAULT_CRITICAL_THRESHOLD = 20.0; // 20 changes

    private final DevelopmentAnalysisRepository analysisRepository;
    private final CommitRepository commitRepository;
    private final RuleEvaluationService ruleEvaluationService;

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    public List<AffectedItemDto> getAffectedItems(UUID analysisId, Instant rangeStart, Instant rangeEnd) {
        DevelopmentAnalysis analysis = analysisRepository.findById(analysisId).orElse(null);
        if (analysis == null) {
            return List.of();
        }

        Thresholds thresholds = getThresholds(analysisId);
        List<Commit> commits = getCommitsForAnalysis(analysis, rangeStart, rangeEnd);

        // Aggregate file changes
        Map<String, FileStats> fileStatsMap = new HashMap<>();

        for (Commit commit : commits) {
            for (FileChange fileChange : commit.getFileChanges()) {
                String filePath = fileChange.getFilePath();
                if (filePath == null) continue;

                FileStats stats = fileStatsMap.computeIfAbsent(filePath, k -> new FileStats(filePath));
                stats.changeCount++;
                if (commit.getAuthorDate() != null &&
                        (stats.lastChangedDate == null || commit.getAuthorDate().isAfter(stats.lastChangedDate))) {
                    stats.lastChangedDate = commit.getAuthorDate();
                }
                if (commit.getAuthor() != null && commit.getAuthor().name() != null) {
                    stats.contributors.add(commit.getAuthor().name());
                }
            }
        }

        return fileStatsMap.values().stream()
                .filter(stats -> stats.changeCount >= thresholds.warning)
                .sorted((a, b) -> Integer.compare(b.changeCount, a.changeCount))
                .limit(50)
                .map(stats -> toAffectedItem(stats, thresholds))
                .toList();
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                TableWidgetData.ColumnDef.builder()
                        .title("File Path")
                        .dataIndex("filePath")
                        .key("filePath")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Change Count")
                        .dataIndex("changeCount")
                        .key("changeCount")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Last Changed")
                        .dataIndex("lastChangedDate")
                        .key("lastChangedDate")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Contributors")
                        .dataIndex("contributorsCount")
                        .key("contributorsCount")
                        .sorter(true)
                        .build()
        );
    }

    private record Thresholds(double warning, double critical) {}

    private Thresholds getThresholds(UUID analysisId) {
        var ruleOpt = ruleEvaluationService.getAtomicRulesWithSelections("ANALYSIS", analysisId).stream()
                .filter(r -> RULE_CODE.equals(r.getRule().getCode()))
                .findFirst();

        double warning = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveWarningThreshold)
                .orElse(DEFAULT_WARNING_THRESHOLD);
        double critical = ruleOpt
                .map(AtomicRuleWithSelection::getEffectiveCriticalThreshold)
                .orElse(DEFAULT_CRITICAL_THRESHOLD);

        return new Thresholds(warning, critical);
    }

    private static class FileStats {
        String filePath;
        int changeCount = 0;
        Instant lastChangedDate;
        Set<String> contributors = new HashSet<>();

        FileStats(String filePath) {
            this.filePath = filePath;
        }
    }

    private AffectedItemDto toAffectedItem(FileStats stats, Thresholds thresholds) {
        String severity = stats.changeCount >= thresholds.critical ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("filePath", stats.filePath);
        metadata.put("changeCount", stats.changeCount);
        metadata.put("lastChangedDate", stats.lastChangedDate != null ? stats.lastChangedDate.toString() : null);
        metadata.put("contributorsCount", stats.contributors.size());
        metadata.put("contributors", List.copyOf(stats.contributors)); // For tooltip display

        String displayName = stats.filePath;
        if (displayName.length() > 80) {
            displayName = "..." + displayName.substring(displayName.length() - 77);
        }

        return AffectedItemDto.builder()
                .id(stats.filePath)
                .displayName(displayName)
                .subjectType("FILE")
                .severity(severity)
                .metadata(metadata)
                .build();
    }

    private List<Commit> getCommitsForAnalysis(DevelopmentAnalysis analysis, Instant rangeStart, Instant rangeEnd) {
        CommitFilterCriteria.CommitFilterCriteriaBuilder builder = CommitFilterCriteria.builder()
                .developmentAnalysisId(analysis.getId())
                .authorDateFrom(rangeStart)
                .authorDateTo(rangeEnd);

        String selectionMode = analysis.getSelectionMode();
        if ("SINGLE_REPO".equals(selectionMode) ||
                (selectionMode == null && analysis.getRepositoryFullName() != null
                        && !"*".equals(analysis.getRepositoryFullName()))) {
            builder.repositoryFullName(analysis.getRepositoryFullName());
        } else if ("FILTER_BY_ORG".equals(selectionMode) && analysis.getOrganization() != null) {
            builder.repositoryFullNamePrefix(analysis.getOrganization() + "/");
        }

        return commitRepository.find(builder.build(), Pageable.unpaged()).getContent();
    }
}
