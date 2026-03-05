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
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Provider for LOW_OWNERSHIP bottleneck affected items.
 * Shows files with no clear owner (many contributors with low ownership each).
 */
@Component
@RequiredArgsConstructor
public class LowOwnershipProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "LOW_OWNERSHIP";
    private static final double DEFAULT_WARNING_THRESHOLD = 30.0; // Max ownership below 30%
    private static final double DEFAULT_CRITICAL_THRESHOLD = 20.0; // Max ownership below 20%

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

        // Aggregate file ownership
        Map<String, FileOwnership> fileOwnershipMap = new HashMap<>();

        for (Commit commit : commits) {
            String authorName = commit.getAuthor() != null ? commit.getAuthor().name() : null;
            if (authorName == null) continue;

            for (FileChange fileChange : commit.getFileChanges()) {
                String filePath = fileChange.getFilePath();
                if (filePath == null) continue;

                FileOwnership ownership = fileOwnershipMap.computeIfAbsent(filePath, k -> new FileOwnership(filePath));
                ownership.totalChanges++;
                ownership.contributorChanges.merge(authorName, 1, Integer::sum);
                if (commit.getAuthorDate() != null &&
                        (ownership.lastChangedDate == null || commit.getAuthorDate().isAfter(ownership.lastChangedDate))) {
                    ownership.lastChangedDate = commit.getAuthorDate();
                }
            }
        }

        return fileOwnershipMap.values().stream()
                .filter(ownership -> ownership.totalChanges >= 5) // At least 5 changes
                .filter(ownership -> ownership.getTotalContributors() >= 3) // At least 3 contributors
                .filter(ownership -> ownership.getMaxOwnershipPercentage() <= thresholds.warning)
                .sorted((a, b) -> Double.compare(a.getMaxOwnershipPercentage(), b.getMaxOwnershipPercentage()))
                .limit(50)
                .map(ownership -> toAffectedItem(ownership, thresholds))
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
                        .title("Contributors")
                        .dataIndex("contributorsCount")
                        .key("contributorsCount")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Max Ownership %")
                        .dataIndex("maxOwnership")
                        .key("maxOwnership")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Last Changed")
                        .dataIndex("lastChangedDate")
                        .key("lastChangedDate")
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

    private static class FileOwnership {
        String filePath;
        int totalChanges = 0;
        Map<String, Integer> contributorChanges = new HashMap<>();
        Instant lastChangedDate;

        FileOwnership(String filePath) {
            this.filePath = filePath;
        }

        double getMaxOwnershipPercentage() {
            if (totalChanges == 0) return 0;
            int maxChanges = contributorChanges.values().stream()
                    .max(Integer::compare)
                    .orElse(0);
            return (maxChanges * 100.0) / totalChanges;
        }

        int getTotalContributors() {
            return contributorChanges.size();
        }
    }

    private AffectedItemDto toAffectedItem(FileOwnership ownership, Thresholds thresholds) {
        double maxOwnership = ownership.getMaxOwnershipPercentage();
        String severity = maxOwnership <= thresholds.critical ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("filePath", ownership.filePath);
        metadata.put("contributorsCount", ownership.getTotalContributors());
        metadata.put("contributors", List.copyOf(ownership.contributorChanges.keySet())); // For tooltip display
        metadata.put("maxOwnership", Math.round(maxOwnership * 10) / 10.0);
        metadata.put("lastChangedDate", ownership.lastChangedDate != null ? ownership.lastChangedDate.toString() : null);

        String displayName = ownership.filePath;
        if (displayName.length() > 80) {
            displayName = "..." + displayName.substring(displayName.length() - 77);
        }

        return AffectedItemDto.builder()
                .id(ownership.filePath)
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
