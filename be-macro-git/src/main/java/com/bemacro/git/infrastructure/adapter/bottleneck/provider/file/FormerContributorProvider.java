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

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Provider for FORMER_CONTRIBUTOR bottleneck affected items.
 * Shows files where the last contributor is no longer active.
 */
@Component
@RequiredArgsConstructor
public class FormerContributorProvider implements BottleneckAffectedItemsProvider {

    private static final String RULE_CODE = "FORMER_CONTRIBUTOR";
    private static final double DEFAULT_WARNING_THRESHOLD = 90.0; // 90 days inactive
    private static final double DEFAULT_CRITICAL_THRESHOLD = 180.0; // 180 days inactive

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
        Instant now = Instant.now();

        // Track last activity per contributor
        Map<String, Instant> contributorLastActivity = new HashMap<>();
        // Track file last change info
        Map<String, FileLastChange> fileLastChangeMap = new HashMap<>();

        for (Commit commit : commits) {
            String authorName = commit.getAuthor() != null ? commit.getAuthor().name() : null;
            if (authorName == null) continue;

            Instant authorDate = commit.getAuthorDate();
            if (authorDate != null) {
                contributorLastActivity.merge(authorName, authorDate,
                        (existing, newDate) -> newDate.isAfter(existing) ? newDate : existing);
            }

            for (FileChange fileChange : commit.getFileChanges()) {
                String filePath = fileChange.getFilePath();
                if (filePath == null) continue;

                FileLastChange existing = fileLastChangeMap.get(filePath);
                if (existing == null || (authorDate != null && authorDate.isAfter(existing.lastChangedDate))) {
                    fileLastChangeMap.put(filePath, new FileLastChange(filePath, authorName, authorDate));
                }
            }
        }

        // Find files where last contributor is inactive
        return fileLastChangeMap.values().stream()
                .filter(fileInfo -> {
                    if (fileInfo.lastContributor == null) return false;
                    Instant lastActivity = contributorLastActivity.get(fileInfo.lastContributor);
                    if (lastActivity == null) return false;
                    long daysSinceActivity = Duration.between(lastActivity, now).toDays();
                    return daysSinceActivity >= thresholds.warning;
                })
                .sorted((a, b) -> {
                    Instant activityA = contributorLastActivity.get(a.lastContributor);
                    Instant activityB = contributorLastActivity.get(b.lastContributor);
                    if (activityA == null) return 1;
                    if (activityB == null) return -1;
                    return activityA.compareTo(activityB); // Oldest activity first
                })
                .limit(50)
                .map(fileInfo -> toAffectedItem(fileInfo, contributorLastActivity, thresholds, now))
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
                        .title("Last Contributor")
                        .dataIndex("lastContributor")
                        .key("lastContributor")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Last Changed")
                        .dataIndex("lastChangedDate")
                        .key("lastChangedDate")
                        .sorter(true)
                        .build(),
                TableWidgetData.ColumnDef.builder()
                        .title("Status")
                        .dataIndex("contributorStatus")
                        .key("contributorStatus")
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

    private static class FileLastChange {
        String filePath;
        String lastContributor;
        Instant lastChangedDate;

        FileLastChange(String filePath, String lastContributor, Instant lastChangedDate) {
            this.filePath = filePath;
            this.lastContributor = lastContributor;
            this.lastChangedDate = lastChangedDate;
        }
    }

    private AffectedItemDto toAffectedItem(FileLastChange fileInfo,
                                           Map<String, Instant> contributorLastActivity,
                                           Thresholds thresholds,
                                           Instant now) {
        Instant lastActivity = contributorLastActivity.get(fileInfo.lastContributor);
        long daysSinceActivity = lastActivity != null ? Duration.between(lastActivity, now).toDays() : 0;

        String severity = daysSinceActivity >= thresholds.critical ? "CRITICAL" : "WARNING";
        String status = daysSinceActivity >= thresholds.critical ? "Inactive (6+ months)" : "Inactive (3+ months)";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("filePath", fileInfo.filePath);
        metadata.put("lastContributor", fileInfo.lastContributor);
        metadata.put("lastChangedDate", fileInfo.lastChangedDate != null ? fileInfo.lastChangedDate.toString() : null);
        metadata.put("contributorStatus", status);

        String displayName = fileInfo.filePath;
        if (displayName.length() > 80) {
            displayName = "..." + displayName.substring(displayName.length() - 77);
        }

        return AffectedItemDto.builder()
                .id(fileInfo.filePath)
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
