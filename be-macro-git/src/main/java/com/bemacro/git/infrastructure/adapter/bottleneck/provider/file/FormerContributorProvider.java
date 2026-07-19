package com.bemacro.git.infrastructure.adapter.bottleneck.provider.file;

import com.bemacro.git.infrastructure.adapter.bottleneck.provider.BottleneckProviderSupport.Thresholds;
import com.bemacro.bottleneck.application.dto.AffectedItemDto;
import com.bemacro.bottleneck.application.service.RuleEvaluationService;
import com.bemacro.git.application.port.output.DevelopmentAnalysisRepository;
import com.bemacro.git.domain.entity.Commit;
import com.bemacro.git.domain.entity.FileChange;
import com.bemacro.git.domain.port.output.CommitRepository;
import com.bemacro.widget.application.dto.response.TableWidgetData;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provider for FORMER_CONTRIBUTOR bottleneck affected items.
 * Shows files where the last contributor is no longer active.
 */
@Component
public class FormerContributorProvider extends AbstractFileRuleProvider {

    private static final String RULE_CODE = "FORMER_CONTRIBUTOR";
    private static final double DEFAULT_WARNING_THRESHOLD = 90.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 180.0;

    public FormerContributorProvider(DevelopmentAnalysisRepository analysisRepository,
                                    CommitRepository commitRepository,
                                    RuleEvaluationService ruleEvaluationService) {
        super(analysisRepository, commitRepository, ruleEvaluationService);
    }

    @Override
    public String getRuleCode() {
        return RULE_CODE;
    }

    @Override
    protected double getDefaultWarningThreshold() {
        return DEFAULT_WARNING_THRESHOLD;
    }

    @Override
    protected double getDefaultCriticalThreshold() {
        return DEFAULT_CRITICAL_THRESHOLD;
    }

    @Override
    public List<TableWidgetData.ColumnDef> getColumns() {
        return List.of(
                buildColumnDef("filePath", "File Path"),
                buildColumnDef("lastContributor", "Last Contributor"),
                buildColumnDef("lastChangedDate", "Last Changed"),
                buildColumnDef("contributorStatus", "Status")
        );
    }

    @Override
    protected List<AffectedItemDto> evaluateAndCollect(List<Commit> commits, Thresholds thresholds) {
        Instant now = Instant.now();

        Map<String, Instant> contributorLastActivity = new HashMap<>();
        Map<String, FileLastChange> fileLastChangeMap = new HashMap<>();

        for (Commit commit : commits) {
            String authorName = Objects.nonNull(commit.getAuthor()) ? commit.getAuthor().name() : null;
            if (Objects.isNull(authorName)) continue;

            Instant authorDate = commit.getAuthorDate();
            if (Objects.nonNull(authorDate)) {
                contributorLastActivity.merge(authorName, authorDate,
                        (existing, newDate) -> newDate.isAfter(existing) ? newDate : existing);
            }

            for (FileChange fileChange : commit.getFileChanges()) {
                String filePath = fileChange.getFilePath();
                if (Objects.isNull(filePath)) continue;

                FileLastChange existing = fileLastChangeMap.get(filePath);
                if (Objects.isNull(existing) || (Objects.nonNull(authorDate) && authorDate.isAfter(existing.lastChangedDate))) {
                    fileLastChangeMap.put(filePath, new FileLastChange(filePath, authorName, authorDate));
                }
            }
        }

        return fileLastChangeMap.values().stream()
                .filter(fileInfo -> {
                    if (Objects.isNull(fileInfo.lastContributor)) return false;
                    Instant lastActivity = contributorLastActivity.get(fileInfo.lastContributor);
                    if (Objects.isNull(lastActivity)) return false;
                    long daysSinceActivity = Duration.between(lastActivity, now).toDays();
                    return daysSinceActivity >= thresholds.warning();
                })
                .sorted((a, b) -> {
                    Instant activityA = contributorLastActivity.get(a.lastContributor);
                    Instant activityB = contributorLastActivity.get(b.lastContributor);
                    if (Objects.isNull(activityA)) return 1;
                    if (Objects.isNull(activityB)) return -1;
                    return activityA.compareTo(activityB);
                })
                .limit(50)
                .map(fileInfo -> toAffectedItem(fileInfo, contributorLastActivity, thresholds, now))
                .toList();
    }

    private AffectedItemDto toAffectedItem(FileLastChange fileInfo,
                                           Map<String, Instant> contributorLastActivity,
                                           Thresholds thresholds,
                                           Instant now) {
        Instant lastActivity = contributorLastActivity.get(fileInfo.lastContributor);
        long daysSinceActivity = Objects.nonNull(lastActivity) ? Duration.between(lastActivity, now).toDays() : 0;

        String severity = daysSinceActivity >= thresholds.critical() ? "CRITICAL" : "WARNING";
        String status = daysSinceActivity >= thresholds.critical() ? "Inactive (6+ months)" : "Inactive (3+ months)";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("filePath", fileInfo.filePath);
        metadata.put("lastContributor", fileInfo.lastContributor);
        metadata.put("lastChangedDate", Objects.nonNull(fileInfo.lastChangedDate) ? fileInfo.lastChangedDate.toString() : null);
        metadata.put("contributorStatus", status);

        return buildFileAffectedItem(fileInfo.filePath, severity, metadata);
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
}
