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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Provider for KNOWLEDGE_ISLAND bottleneck affected items.
 * Shows files where one person has overwhelming ownership (knowledge island).
 */
@Component
public class KnowledgeIslandProvider extends AbstractFileRuleProvider {

    private static final String RULE_CODE = "KNOWLEDGE_ISLAND";
    private static final double DEFAULT_WARNING_THRESHOLD = 80.0;
    private static final double DEFAULT_CRITICAL_THRESHOLD = 95.0;

    public KnowledgeIslandProvider(DevelopmentAnalysisRepository analysisRepository,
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
                buildColumnDef("primaryContributor", "Primary Contributor"),
                buildColumnDef("ownershipPercentage", "Ownership %"),
                buildColumnDef("totalContributors", "Total Contributors")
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
            }
        }

        return fileOwnershipMap.values().stream()
                .filter(ownership -> ownership.totalChanges >= 3)
                .filter(ownership -> ownership.getMaxOwnershipPercentage() >= thresholds.warning())
                .sorted((a, b) -> Double.compare(b.getMaxOwnershipPercentage(), a.getMaxOwnershipPercentage()))
                .limit(50)
                .map(ownership -> toAffectedItem(ownership, thresholds))
                .toList();
    }

    private AffectedItemDto toAffectedItem(FileOwnership ownership, Thresholds thresholds) {
        double ownershipPct = ownership.getMaxOwnershipPercentage();
        String severity = ownershipPct >= thresholds.critical() ? "CRITICAL" : "WARNING";

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("filePath", ownership.filePath);
        metadata.put("primaryContributor", ownership.getPrimaryContributor());
        metadata.put("ownershipPercentage", Math.round(ownershipPct * 10) / 10.0);
        metadata.put("totalContributors", ownership.getTotalContributors());
        metadata.put("contributors", List.copyOf(ownership.contributorChanges.keySet()));

        return buildFileAffectedItem(ownership.filePath, severity, metadata);
    }

    private static class FileOwnership {
        String filePath;
        int totalChanges = 0;
        Map<String, Integer> contributorChanges = new HashMap<>();

        FileOwnership(String filePath) {
            this.filePath = filePath;
        }

        String getPrimaryContributor() {
            return contributorChanges.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(null);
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
