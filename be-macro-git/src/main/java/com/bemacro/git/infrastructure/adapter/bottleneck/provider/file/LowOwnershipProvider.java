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

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provider for LOW_OWNERSHIP bottleneck affected items.
 * Shows files with no clear owner (many contributors with low ownership each).
 */
@Component
public class LowOwnershipProvider extends AbstractFileRuleProvider {

    private static final String RULE_CODE = "LOW_OWNERSHIP";
    // INVERTED thresholds — lower ownership is worse
    private static final double DEFAULT_WARNING_THRESHOLD = 30.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 20.0;

    public LowOwnershipProvider(DevelopmentAnalysisRepository analysisRepository,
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
                buildColumnDef("contributorsCount", "Contributors"),
                buildColumnDef("maxOwnership", "Max Ownership %"),
                buildColumnDef("lastChangedDate", "Last Changed")
        );
    }

    @Override
    protected List<AffectedItemDto> evaluateAndCollect(List<Commit> commits, Thresholds thresholds) {
        Map<String, FileOwnership> fileOwnershipMap = new HashMap<>();

        for (Commit commit : commits) {
            String authorName = Objects.nonNull(commit.getAuthor()) ? commit.getAuthor().name() : null;
            if (Objects.isNull(authorName)) continue;

            for (FileChange fileChange : commit.getFileChanges()) {
                String filePath = fileChange.getFilePath();
                if (Objects.isNull(filePath)) continue;

                FileOwnership ownership = fileOwnershipMap.computeIfAbsent(filePath, FileOwnership::new);
                ownership.totalChanges++;
                ownership.contributorChanges.merge(authorName, 1, Integer::sum);
                if (Objects.nonNull(commit.getAuthorDate()) &&
                        (Objects.isNull(ownership.lastChangedDate) || commit.getAuthorDate().isAfter(ownership.lastChangedDate))) {
                    ownership.lastChangedDate = commit.getAuthorDate();
                }
            }
        }

        return fileOwnershipMap.values().stream()
                .filter(ownership -> ownership.totalChanges >= 5)
                .filter(ownership -> ownership.getTotalContributors() >= 3)
                .filter(ownership -> ownership.getMaxOwnershipPercentage() <= thresholds.warning())
                .sorted((a, b) -> Double.compare(a.getMaxOwnershipPercentage(), b.getMaxOwnershipPercentage()))
                .limit(50)
                .map(ownership -> toAffectedItem(ownership, thresholds))
                .toList();
    }

    private AffectedItemDto toAffectedItem(FileOwnership ownership, Thresholds thresholds) {
        double maxOwnership = ownership.getMaxOwnershipPercentage();
        String severity = maxOwnership <= thresholds.critical() ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("filePath", ownership.filePath);
        metadata.put("contributorsCount", ownership.getTotalContributors());
        metadata.put("contributors", List.copyOf(ownership.contributorChanges.keySet()));
        metadata.put("maxOwnership", Math.round(maxOwnership * 10) / 10.0);
        metadata.put("lastChangedDate", Objects.nonNull(ownership.lastChangedDate) ? ownership.lastChangedDate.toString() : null);

        return buildFileAffectedItem(ownership.filePath, severity, metadata);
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
}
